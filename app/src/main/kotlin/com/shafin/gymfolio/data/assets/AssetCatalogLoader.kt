package com.shafin.gymfolio.data.assets

import android.content.Context
import android.util.LruCache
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

/**
 * Loads bundled offline assets (473 exercises, MIT MuscleMap geometry, and
 * gzip-compressed aligned 2-frame black & white vector illustrations).
 */
class AssetCatalogLoader(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val animCache = LruCache<String, ExerciseAnimData>(64)

    @Volatile
    private var cachedExercises: List<BundledExercise>? = null

    @Volatile
    private var cachedAnimsRoot: WeakReference<JsonObject>? = null

    suspend fun loadExercises(): List<BundledExercise> = withContext(Dispatchers.IO) {
        cachedExercises?.let { return@withContext it }
        val text = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<BundledExercise>>(text).also { cachedExercises = it }
    }

    suspend fun loadBodyPathsJson(): String = withContext(Dispatchers.IO) {
        context.assets.open("body_paths.json").bufferedReader().use { it.readText() }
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
}
