package com.shafin.gymfolio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path

private const val HEAD_PATH =
    "M54 21.6 C60.2 21.6 62.4 25.4 62.2 31.6 C62.0 37.8 59.0 43.0 54 43.0 C49.0 43.0 46.0 37.8 45.8 31.6 C45.6 25.4 47.8 21.6 54 21.6 Z"
private const val CHEVRON_PATH =
    "M22.2 34.4 L51.4 48.2 C53.0 49.0 55.0 49.0 56.6 48.2 L85.8 34.4 C87.2 33.7 87.8 35.1 87.7 37.6 C87.6 42.2 85.4 46.2 81.4 49.0 L56.8 64.2 C55.1 65.3 52.9 65.3 51.2 64.2 L26.6 49.0 C22.6 46.2 20.4 42.2 20.3 37.6 C20.2 35.1 20.8 33.7 22.2 34.4 Z"
private const val TORSO_PATH =
    "M35.6 60.2 L52.0 70.6 C53.2 71.4 54.8 71.4 56.0 70.6 L72.4 60.2 C73.1 59.7 73.3 60.6 72.9 61.6 L66.6 76.4 C66.1 77.6 65.2 78.7 64.1 79.5 L55.8 85.6 C54.7 86.4 53.3 86.4 52.2 85.6 L43.9 79.5 C42.8 78.7 41.9 77.6 41.4 76.4 L35.1 61.6 C34.7 60.6 34.9 59.7 35.6 60.2 Z"

private val headComposePath: Path by lazy { PathParser().parsePathString(HEAD_PATH).toPath() }
private val chevronComposePath: Path by lazy { PathParser().parsePathString(CHEVRON_PATH).toPath() }
private val torsoComposePath: Path by lazy { PathParser().parsePathString(TORSO_PATH).toPath() }

/**
 * Symmetrical 3-shape GymFolio mark adapted automatically to Dark/Light and
 * Material You accent colors.
 */
@Composable
fun GymFolioLogo(
    bodyColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f
        scale(scaleX = sx, scaleY = sy, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(headComposePath, color = bodyColor)
            drawPath(chevronComposePath, color = accentColor)
            drawPath(torsoComposePath, color = bodyColor)
        }
    }
}
