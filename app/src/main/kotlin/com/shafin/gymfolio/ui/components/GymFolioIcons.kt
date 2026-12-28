package com.shafin.gymfolio.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Compact, zero-bloat vector icon set replacing the large material-icons-extended library. */
object GymFolioIcons {

    private fun strokeIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(20f)
                curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                horizontalLineTo(15f)
                verticalLineTo(15f)
                horizontalLineTo(9f)
                verticalLineTo(21f)
                horizontalLineTo(4f)
                curveTo(3.45f, 21f, 3f, 20.55f, 3f, 20f)
                close()
            }
        }
    }

    val Plans: ImageVector by lazy {
        strokeIcon("Plans") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 4f); horizontalLineTo(19f)
                curveTo(20.1f, 4f, 21f, 4.9f, 21f, 6f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(6f)
                curveTo(3f, 4.9f, 3.9f, 4f, 5f, 4f)
                close()
                moveTo(8f, 2f); verticalLineTo(6f)
                moveTo(16f, 2f); verticalLineTo(6f)
                moveTo(3f, 9f); horizontalLineTo(21f)
            }
        }
    }

    val Stats: ImageVector by lazy {
        strokeIcon("Stats") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 20f); horizontalLineTo(20f)
                moveTo(7f, 16f); verticalLineTo(11f)
                moveTo(12f, 16f); verticalLineTo(7f)
                moveTo(17f, 16f); verticalLineTo(8f)
            }
        }
    }

    val Dumbbell: ImageVector by lazy {
        strokeIcon("Dumbbell") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 6.5f); verticalLineTo(17.5f)
                moveTo(17.5f, 6.5f); verticalLineTo(17.5f)
                moveTo(4f, 9f); verticalLineTo(15f)
                moveTo(20f, 9f); verticalLineTo(15f)
                moveTo(6.5f, 12f); horizontalLineTo(17.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
                moveTo(12f, 2f); verticalLineTo(4.5f)
                moveTo(12f, 19.5f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(19.07f, 19.07f)
                moveTo(2f, 12f); horizontalLineTo(4.5f)
                moveTo(19.5f, 12f); horizontalLineTo(22f)
                moveTo(4.93f, 19.07f); lineTo(6.7f, 17.3f)
                moveTo(17.3f, 6.7f); lineTo(19.07f, 4.93f)
            }
        }
    }

    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f); horizontalLineTo(5f)
                moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        strokeIcon("Play") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 5.5f)
                verticalLineTo(18.5f)
                curveTo(7f, 19.28f, 7.85f, 19.76f, 8.52f, 19.35f)
                lineTo(18.72f, 12.85f)
                curveTo(19.35f, 12.45f, 19.35f, 11.55f, 18.72f, 11.15f)
                lineTo(8.52f, 4.65f)
                curveTo(7.85f, 4.24f, 7f, 4.72f, 7f, 5.5f)
                close()
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
            }
        }
    }

    val Pen: ImageVector by lazy {
        strokeIcon("Pen") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 20f); horizontalLineTo(21f)
                moveTo(16.5f, 3.5f)
                curveTo(17.33f, 2.67f, 18.67f, 2.67f, 19.5f, 3.5f)
                curveTo(20.33f, 4.33f, 20.33f, 5.67f, 19.5f, 6.5f)
                lineTo(7f, 19f)
                lineTo(3f, 20f)
                lineTo(4f, 16f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        strokeIcon("Minus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 12f); horizontalLineTo(18f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(11f, 4f)
                curveTo(14.87f, 4f, 18f, 7.13f, 18f, 11f)
                curveTo(18f, 14.87f, 14.87f, 18f, 11f, 18f)
                curveTo(7.13f, 18f, 4f, 14.87f, 4f, 11f)
                curveTo(4f, 7.13f, 7.13f, 4f, 11f, 4f)
                close()
                moveTo(20f, 20f); lineTo(16.2f, 16.2f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 15f); verticalLineTo(4f)
                moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
                moveTo(4f, 16f); verticalLineTo(19f)
                curveTo(4f, 19.55f, 4.45f, 20f, 5f, 20f)
                horizontalLineTo(19f)
                curveTo(19.55f, 20f, 20f, 19.55f, 20f, 19f)
                verticalLineTo(16f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        strokeIcon("MoreVert") {
            listOf(5f, 12f, 19f).forEach { cy ->
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12f, cy - 1.8f)
                    curveTo(13f, cy - 1.8f, 13.8f, cy - 1f, 13.8f, cy)
                    curveTo(13.8f, cy + 1f, 13f, cy + 1.8f, 12f, cy + 1.8f)
                    curveTo(11f, cy + 1.8f, 10.2f, cy + 1f, 10.2f, cy)
                    curveTo(10.2f, cy - 1f, 11f, cy - 1.8f, 12f, cy - 1.8f)
                    close()
                }
            }
        }
    }
}
