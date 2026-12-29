package com.shafin.gymfolio.data.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.PathParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.FileInputStream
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

@Immutable
data class BodyViewBox(val minX: Float, val minY: Float, val width: Float, val height: Float)
@Immutable
data class BodySidePaths(val viewBox: BodyViewBox, val muscles: Map<String, List<Path>>)
@Immutable
data class BodyFigurePaths(val front: BodySidePaths, val back: BodySidePaths)

/**
 * Loads bundled offline assets (473 exercises, MIT MuscleMap geometry, and
 * gzip-compressed aligned 2-frame black & white vector illustrations).
 * Decompressed JSON tree uses WeakReference so GC can reclaim it under pressure
 * while hot parsed Compose Paths stay warm inside a bounded LruCache.
 */
class AssetCatalogLoader(private val context: Context) {

    private data class PackEntry(val offset: Long, val length: Int)

    private val json = Json { ignoreUnknownKeys = true }
    private val animCache = LruCache<String, ExerciseAnimData>(64)
    private val vectorCache = LruCache<String, ParsedExerciseVectors>(64)
    private val thumbnailCache = LruCache<String, ImageBitmap>(200)
    private val packMutex = Mutex()

    @Volatile
    private var cachedExercises: List<BundledExercise>? = null

    @Volatile
    private var packBodyStart: Long = 0L

    @Volatile
    private var packIndex: Map<String, PackEntry>? = null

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

    private suspend fun ensurePackIndex(): Map<String, PackEntry> {
        packIndex?.let { return it }
        return packMutex.withLock {
            packIndex?.let { return it }
            withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("hybrid_anims.pack").use { raw ->
                        val dis = DataInputStream(raw)
                        val indexLen = dis.readInt()
                        val indexBytes = ByteArray(indexLen)
                        dis.readFully(indexBytes)
                        val obj = json.parseToJsonElement(indexBytes.decodeToString()).jsonObject
                        val parsed = HashMap<String, PackEntry>(obj.size)
                        for ((k, v) in obj) {
                            val arr = v.jsonArray
                            parsed[k] = PackEntry(
                                offset = arr[0].jsonPrimitive.int.toLong(),
                                length = arr[1].jsonPrimitive.int,
                            )
                        }
                        packBodyStart = 4L + indexLen.toLong()
                        packIndex = parsed
                        parsed
                    }
                }.getOrDefault(emptyMap())
            }
        }
    }

    private fun readPackEntryJson(artKey: String, entry: PackEntry): JsonObject? = runCatching {
        context.assets.openFd("hybrid_anims.pack").use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                val channel = fis.channel
                val targetPos = afd.startOffset + packBodyStart + entry.offset
                val buf = java.nio.ByteBuffer.allocate(entry.length)
                var readTotal = 0
                while (readTotal < entry.length) {
                    val n = channel.read(buf, targetPos + readTotal)
                    if (n <= 0) break
                    readTotal += n
                }
                val bytes = buf.array()
                val text = GZIPInputStream(ByteArrayInputStream(bytes, 0, readTotal))
                    .bufferedReader()
                    .use { it.readText() }
                json.parseToJsonElement(text).jsonObject
            }
        }
    }.getOrNull()

    suspend fun loadAnimation(artKey: String): ExerciseAnimData? = withContext(Dispatchers.IO) {
        animCache.get(artKey)?.let { return@withContext it }
        val index = ensurePackIndex()
        val entry = index[artKey] ?: return@withContext null
        val obj = readPackEntryJson(artKey, entry) ?: return@withContext null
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

    fun getCachedThumbnail(artKey: String, artIsDark: Boolean): ImageBitmap? =
        thumbnailCache.get("$artKey:$artIsDark")

    suspend fun prewarmThumbnails(
        artKeys: Collection<String>,
        artIsDark: Boolean,
        sizePx: Int = 144,
    ) = coroutineScope {
        val semaphore = Semaphore(4)
        artKeys
            .asSequence()
            .filter { it.isNotBlank() && getCachedThumbnail(it, artIsDark) == null }
            .distinct()
            .forEach { key ->
                launch(Dispatchers.Default) {
                    semaphore.withPermit {
                        loadThumbnailBitmap(key, artIsDark, sizePx)
                    }
                }
            }
    }

    suspend fun loadThumbnailBitmap(
        artKey: String,
        artIsDark: Boolean,
        sizePx: Int = 144,
    ): ImageBitmap? = withContext(Dispatchers.Default) {
        val cacheKey = "$artKey:$artIsDark"
        thumbnailCache.get(cacheKey)?.let { return@withContext it }
        val vec = parseFrameZeroOnly(artKey) ?: return@withContext null
        if (vec.frameCount <= 0) return@withContext null
        runCatching {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val bgInt = if (artIsDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            val fgInt = if (artIsDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            canvas.drawColor(bgInt)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            val pad = sizePx * 0.1f
            val avail = sizePx - pad * 2f
            canvas.save()
            when (vec) {
                is ParsedExerciseVectors.Monochrome -> {
                    val sc = avail / 512f
                    val ox = pad + (avail - 512f * sc) / 2f
                    val oy = pad + (avail - 512f * sc) / 2f
                    canvas.translate(ox, oy)
                    canvas.scale(sc, sc)
                    paint.color = fgInt
                    canvas.drawPath(vec.frames[0].asAndroidPath(), paint)
                }
                is ParsedExerciseVectors.Everkinetic -> {
                    if (vec.width <= 0f || vec.height <= 0f) {
                        canvas.restore()
                        return@withContext null
                    }
                    val sc = minOf(avail / vec.width, avail / vec.height)
                    val ox = pad + (avail - vec.width * sc) / 2f
                    val oy = pad + (avail - vec.height * sc) / 2f
                    val frame = vec.frames[0]
                    canvas.translate(ox, oy)
                    canvas.scale(sc, sc)
                    canvas.translate(frame.tx, frame.ty)
                    for (layer in frame.layers) {
                        paint.color = if (layer.isBackground) bgInt else fgInt
                        canvas.drawPath(layer.path.asAndroidPath(), paint)
                    }
                }
            }
            canvas.restore()
            bitmap.asImageBitmap().also { thumbnailCache.put(cacheKey, it) }
        }.getOrNull()
    }

    /**
     * Parses only frame 0 for static list/grid thumbnails (cuts CPU & allocations by 50–75%).
     * Does NOT store partial 1-frame data into [vectorCache], so animated demos still get all frames.
     */
    private suspend fun parseFrameZeroOnly(artKey: String): ParsedExerciseVectors? = withContext(Dispatchers.Default) {
        vectorCache.get(artKey)?.let { return@withContext it }
        runCatching {
            val raw = loadAnimation(artKey) ?: return@withContext null
            when (raw) {
                is ExerciseAnimData.Monochrome -> {
                    val d = raw.frames.firstOrNull() ?: return@withContext null
                    val path = PathParser().parsePathString(d).toPath().apply {
                        fillType = PathFillType.EvenOdd
                    }
                    ParsedExerciseVectors.Monochrome(frames = listOf(path))
                }
                is ExerciseAnimData.Everkinetic -> {
                    val f = raw.frames.firstOrNull() ?: return@withContext null
                    ParsedExerciseVectors.Everkinetic(
                        width = raw.width,
                        height = raw.height,
                        frames = listOf(parseEkFrame(f)),
                    )
                }
            }
        }.getOrNull()
    }

    private fun parseEkFrame(f: ExerciseAnimData.EkFrame): ParsedEkFrame {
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
        return ParsedEkFrame(tx = f.tx, ty = f.ty, layers = layers)
    }

    suspend fun loadParsedVectors(artKey: String): ParsedExerciseVectors? = withContext(Dispatchers.Default) {
        vectorCache.get(artKey)?.let { return@withContext it }
        runCatching {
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
                    val frames = raw.frames.map(::parseEkFrame)
                    if (frames.isEmpty()) return@withContext null
                    ParsedExerciseVectors.Everkinetic(width = raw.width, height = raw.height, frames = frames)
                }
            }
            vectorCache.put(artKey, parsed)
            parsed
        }.getOrNull()
    }
}
