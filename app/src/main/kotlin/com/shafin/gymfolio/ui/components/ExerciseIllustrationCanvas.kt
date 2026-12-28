package com.shafin.gymfolio.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.assets.ParsedExerciseVectors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Renders aligned 2-frame B&W exercise vectors (Everkinetic + Workout Guide EvenOdd)
 * or a user-attached custom photo URI.
 *
 * Efficiency rule:
 * - Static Frame 0 when animate == false (scrolling lists = 0% idle CPU).
 * - 700ms frame toggle ONLY in full-screen Exercise Demo when animate && !paused.
 */
@Composable
fun ExerciseIllustration(
    artKey: String?,
    customMediaUri: String?,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    animate: Boolean,
    paused: Boolean = false,
    onFrameChanged: ((Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bgColor = if (artIsDark) Color.Black else Color.White
    val fgColor = if (artIsDark) Color.White else Color.Black

    var customBitmap by remember(customMediaUri) { mutableStateOf<ImageBitmap?>(null) }
    var thumbBitmap by remember(artKey, artIsDark, animate) {
        mutableStateOf(
            if (!animate && !artKey.isNullOrBlank()) assetCatalog.getCachedThumbnail(artKey, artIsDark)
            else null,
        )
    }
    var vectors by remember(artKey, animate) { mutableStateOf<ParsedExerciseVectors?>(null) }
    var frameIndex by remember(artKey) { mutableIntStateOf(0) }

    LaunchedEffect(customMediaUri) {
        if (!customMediaUri.isNullOrBlank()) {
            customBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(customMediaUri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            customBitmap = null
        }
    }

    LaunchedEffect(artKey, artIsDark, animate, customMediaUri) {
        if (!customMediaUri.isNullOrBlank()) return@LaunchedEffect
        if (artKey.isNullOrBlank()) {
            thumbBitmap = null
            vectors = null
            return@LaunchedEffect
        }
        if (!animate) {
            if (thumbBitmap == null) {
                thumbBitmap = assetCatalog.loadThumbnailBitmap(artKey, artIsDark)
            }
        } else {
            vectors = assetCatalog.loadParsedVectors(artKey)
            frameIndex = 0
            onFrameChanged?.invoke(0, vectors?.frameCount ?: 0)
        }
    }

    val totalFrames = vectors?.frameCount ?: 0
    LaunchedEffect(animate, paused, totalFrames) {
        if (animate && !paused && totalFrames > 1) {
            while (true) {
                delay(700L)
                frameIndex = (frameIndex + 1) % totalFrames
                onFrameChanged?.invoke(frameIndex, totalFrames)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = customBitmap
        val thumb = thumbBitmap
        val vec = vectors
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp,
                    contentDescription = "Exercise media",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !animate && thumb != null -> {
                Image(
                    bitmap = thumb,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            animate && vec != null -> {
                val safeIdx = if (vec.frameCount > 0) frameIndex % vec.frameCount else 0
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                ) {
                    if (size.width <= 0f || size.height <= 0f || vec.frameCount <= 0) return@Canvas
                    when (vec) {
                        is ParsedExerciseVectors.Monochrome -> {
                            val vb = 512f
                            val sc = minOf(size.width / vb, size.height / vb)
                            val ox = (size.width - vb * sc) / 2f
                            val oy = (size.height - vb * sc) / 2f
                            translate(ox, oy) {
                                scale(sc, sc, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                                    drawPath(path = vec.frames[safeIdx], color = fgColor)
                                }
                            }
                        }
                        is ParsedExerciseVectors.Everkinetic -> {
                            if (vec.width <= 0f || vec.height <= 0f) return@Canvas
                            val sc = minOf(size.width / vec.width, size.height / vec.height)
                            val ox = (size.width - vec.width * sc) / 2f
                            val oy = (size.height - vec.height * sc) / 2f
                            val frame = vec.frames[safeIdx]
                            translate(ox, oy) {
                                scale(sc, sc, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                                    translate(frame.tx, frame.ty) {
                                        for (layer in frame.layers) {
                                            drawPath(
                                                path = layer.path,
                                                color = if (layer.isBackground) bgColor else fgColor,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                Icon(
                    imageVector = GymFolioIcons.Dumbbell,
                    contentDescription = null,
                    tint = fgColor.copy(alpha = 0.4f),
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}
