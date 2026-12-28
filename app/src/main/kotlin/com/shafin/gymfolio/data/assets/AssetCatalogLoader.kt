package com.shafin.gymfolio.data.assets

import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.PathParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.lang.ref.WeakReference
import java.util.zip.GZIPInputStream

@Serializable
data class BundledExercise(
    val id: String,
    val art: String? = null,
    val name: String,
    val eq: String = "Custom",
    val group: String = "Core",
    val defaultWeightKg: Double? = null,
    val primary: List<String> = emptyList(),
    val secondary: List<String> = emptyList(),
    val cues: List<String> = emptyList(),
)

sealed interface ExerciseAnimData {
    data class Monochrome(val frames: List<String>) : ExerciseAnimData
    data class Everkinetic(val width: Float, val height: Float, val frames: List<EkFrame>) : ExerciseAnimData
    data class EkFrame(val tx: Float, val ty: Float, val svgInner: String)
}

data class ParsedEkLayer(
    val isBackground: Boolean,
    val path: Path,
)

data class ParsedEkFrame(
    val tx: Float,
    val ty: Float,
    val layers: List<ParsedEkLayer>,
)

sealed interface ParsedExerciseVectors {
    val frameCount: Int
    data class Monochrome(val frames: List<Path>) : ParsedExerciseVectors {
        override val frameCount: Int get() = frames.size
    }
    data class Everkinetic(
        val width: Float,
        val height: Float,
        val frames: List<ParsedEkFrame>,
    ) : ParsedExerciseVectors {
        override val frameCount: Int get() = frames.size
    }
}

data class BodyViewBox(val minX: Float, val minY: Float, val width: Float, val height: Float)
data class BodySidePaths(val viewBox: BodyViewBox, val muscles: Map<String, List<Path>>)
data class BodyFigurePaths(val front: BodySidePaths, val back: BodySidePaths)

/**
 * Loads bundled offline assets (473 exercises, MIT MuscleMap geometry, and
 * gzip-compressed aligned 2-frame black & white vector illustrations).
 * Decompressed JSON tree uses WeakReference so GC can reclaim it under pressure
 * while hot parsed Compose Paths stay warm inside a bounded LruCache.
 */
class AssetCatalogLoader(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val animCache = LruCache<String, ExerciseAnimData>(64)
    private val vectorCache = LruCache<String, ParsedExerciseVectors>(64)

    @Volatile
    private var cachedExercises: List<BundledExercise>? = null

    @Volatile
    private var cachedAnimsRoot: WeakReference<JsonObject>? = null

    @Volatile
    private var cachedBodyPathsRoot: JsonObject? = null

    private val bodyFigureCache = mutableMapOf<Boolean, BodyFigurePaths>()

    private val gGroupRegex = Regex("""<g\b[^>]*fill="([^"]+)"[^>]*>([\s\S]*?)</g>""", RegexOption.IGNORE_CASE)
    private val pathDRegex = Regex("""<path\b[^>]*\bd="([^"]+)"[^>]*/?>""", RegexOption.IGNORE_CASE)

    suspend fun loadExercises(): List<BundledExercise> = withContext(Dispatchers.IO) {
        cachedExercises?.let { return@withContext it }
        val text = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<BundledExercise>>(text).also { cachedExercises = it }
    }

    suspend fun loadBodyPathsJson(): String = withContext(Dispatchers.IO) {
        context.assets.open("body_paths.json").bufferedReader().use { it.readText() }
    }

    suspend fun loadBodyFigurePaths(isFemale: Boolean): BodyFigurePaths = withContext(Dispatchers.Default) {
        synchronized(bodyFigureCache) {
            bodyFigureCache[isFemale]?.let { return@withContext it }
        }
        val root = cachedBodyPathsRoot ?: run {
            val raw = context.assets.open("body_paths.json").bufferedReader().use { it.readText() }
            json.parseToJsonElement(raw).jsonObject.also { cachedBodyPathsRoot = it }
        }
        val key = if (isFemale) "female" else "male"
        val figObj = root[key]?.jsonObject ?: root["male"]!!.jsonObject
        val front = parseSidePaths(figObj["front"]!!.jsonObject)
        val back = parseSidePaths(figObj["back"]!!.jsonObject)
        BodyFigurePaths(front = front, back = back).also {
            synchronized(bodyFigureCache) { bodyFigureCache[isFemale] = it }
        }
    }

    private fun parseSidePaths(obj: JsonObject): BodySidePaths {
        val vbParts = (obj["vb"]?.jsonPrimitive?.content ?: "0 0 727 1280")
            .trim()
            .split(Regex("\\s+"))
            .mapNotNull { it.toFloatOrNull() }
        val vb = BodyViewBox(
            minX = vbParts.getOrElse(0) { 0f },
            minY = vbParts.getOrElse(1) { 0f },
            width = vbParts.getOrElse(2) { 727f },
            height = vbParts.getOrElse(3) { 1280f },
        )
        val musclesObj = obj["p"]?.jsonObject ?: return BodySidePaths(vb, emptyMap())
        val map = linkedMapOf<String, List<Path>>()
        for ((slug, arr) in musclesObj) {
            val paths = arr.jsonArray.mapNotNull { el ->
                val d = el.jsonPrimitive.content
                runCatching {
                    PathParser().parsePathString(d).toPath().apply {
                        fillType = PathFillType.EvenOdd
                    }
                }.getOrNull()
            }
            if (paths.isNotEmpty()) map[slug] = paths
        }
        return BodySidePaths(viewBox = vb, muscles = map)
    }

    suspend fun loadAnimation(artKey: String): ExerciseAnimData? = withContext(Dispatchers.IO) {
        animCache.get(artKey)?.let { return@withContext it }
        val root = cachedAnimsRoot?.get() ?: run {
            val raw = GZIPInputStream(context.assets.open("hybrid_anims.json.gz"))
                .bufferedReader()
                .use { it.readText() }
            json.parseToJsonElement(raw).jsonObject.also { cachedAnimsRoot = WeakReference(it) }
        }
        val obj = root[artKey]?.jsonObject ?: return@withContext null
        val type = obj["t"]?.jsonPrimitive?.content ?: return@withContext null
        val parsed: ExerciseAnimData = if (type == "ek") {
            val w = obj["w"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 240f
            val h = obj["h"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 240f
            val frames = obj["f"]?.jsonArray?.mapNotNull { el ->
                val f = el.jsonObject
                val g = f["g"]?.jsonPrimitive?.content ?: return@mapNotNull null
                ExerciseAnimData.EkFrame(
                    tx = f["tx"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f,
                    ty = f["ty"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f,
                    svgInner = g,
                )
            } ?: emptyList()
            ExerciseAnimData.Everkinetic(width = w, height = h, frames = frames)
        } else {
            val frames = obj["f"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
            ExerciseAnimData.Monochrome(frames = frames)
        }
        animCache.put(artKey, parsed)
        parsed
    }

    suspend fun loadParsedVectors(artKey: String): ParsedExerciseVectors? = withContext(Dispatchers.Default) {
        vectorCache.get(artKey)?.let { return@withContext it }
        val raw = loadAnimation(artKey) ?: return@withContext null
        val parsed: ParsedExerciseVectors = when (raw) {
            is ExerciseAnimData.Monochrome -> {
                val paths = raw.frames.mapNotNull { d ->
                    runCatching {
                        PathParser().parsePathString(d).toPath().apply {
                            fillType = PathFillType.EvenOdd
                        }
                    }.getOrNull()
                }
                if (paths.isEmpty()) return@withContext null
                ParsedExerciseVectors.Monochrome(frames = paths)
            }
            is ExerciseAnimData.Everkinetic -> {
                val frames = raw.frames.map { f ->
                    val layers = mutableListOf<ParsedEkLayer>()
                    val groups = gGroupRegex.findAll(f.svgInner).toList()
                    if (groups.isNotEmpty()) {
                        for (g in groups) {
                            val fill = g.groupValues[1].trim().lowercase()
                            val isBg = fill == "#fff" || fill == "#ffffff"
                            val inner = g.groupValues[2]
                            for (pm in pathDRegex.findAll(inner)) {
                                val d = pm.groupValues[1]
                                runCatching {
                                    PathParser().parsePathString(d).toPath().apply {
                                        fillType = PathFillType.EvenOdd
                                    }
                                }.getOrNull()?.let { path ->
                                    layers.add(ParsedEkLayer(isBackground = isBg, path = path))
                                }
                            }
                        }
                    } else {
                        for (pm in pathDRegex.findAll(f.svgInner)) {
                            val d = pm.groupValues[1]
                            runCatching {
                                PathParser().parsePathString(d).toPath().apply {
                                    fillType = PathFillType.EvenOdd
                                }
                            }.getOrNull()?.let { path ->
                                layers.add(ParsedEkLayer(isBackground = false, path = path))
                            }
                        }
                    }
                    ParsedEkFrame(tx = f.tx, ty = f.ty, layers = layers)
                }
                if (frames.isEmpty()) return@withContext null
                ParsedExerciseVectors.Everkinetic(width = raw.width, height = raw.height, frames = frames)
            }
        }
        vectorCache.put(artKey, parsed)
        parsed
    }
}
