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
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Center bore hole
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
                // Material gear teeth perimeter
                moveTo(19.4f, 15f)
                curveTo(19.27f, 15.3f, 19.23f, 15.65f, 19.3f, 15.98f)
                curveTo(19.38f, 16.3f, 19.55f, 16.59f, 19.79f, 16.82f)
                lineTo(19.85f, 16.88f)
                curveTo(20.63f, 17.66f, 20.63f, 18.93f, 19.85f, 19.71f)
                curveTo(19.07f, 20.49f, 17.8f, 20.49f, 17.02f, 19.71f)
                lineTo(16.96f, 19.65f)
                curveTo(16.73f, 19.41f, 16.44f, 19.24f, 16.12f, 19.16f)
                curveTo(15.79f, 19.09f, 15.44f, 19.13f, 15.14f, 19.26f)
                curveTo(14.84f, 19.39f, 14.59f, 19.6f, 14.42f, 19.88f)
                curveTo(14.24f, 20.15f, 14.15f, 20.47f, 14.15f, 20.79f)
                verticalLineTo(21f)
                curveTo(14.15f, 22.1f, 13.25f, 23f, 12.15f, 23f)
                curveTo(11.05f, 23f, 10.15f, 22.1f, 10.15f, 21f)
                verticalLineTo(20.91f)
                curveTo(10.14f, 20.23f, 9.73f, 19.62f, 9.1f, 19.35f)
                curveTo(8.8f, 19.22f, 8.45f, 19.18f, 8.12f, 19.25f)
                curveTo(7.8f, 19.33f, 7.51f, 19.5f, 7.28f, 19.74f)
                lineTo(7.22f, 19.8f)
                curveTo(6.44f, 20.58f, 5.17f, 20.58f, 4.39f, 19.8f)
                curveTo(3.61f, 19.02f, 3.61f, 17.75f, 4.39f, 16.97f)
                lineTo(4.45f, 16.91f)
                curveTo(4.69f, 16.68f, 4.86f, 16.39f, 4.94f, 16.07f)
                curveTo(5.01f, 15.74f, 4.97f, 15.39f, 4.84f, 15.09f)
                curveTo(4.71f, 14.79f, 4.5f, 14.54f, 4.22f, 14.37f)
                curveTo(3.95f, 14.19f, 3.63f, 14.1f, 3.31f, 14.1f)
                horizontalLineTo(3.15f)
                curveTo(2.05f, 14.1f, 1.15f, 13.2f, 1.15f, 12.1f)
                curveTo(1.15f, 11f, 2.05f, 10.1f, 3.15f, 10.1f)
                horizontalLineTo(3.24f)
                curveTo(3.92f, 10.09f, 4.53f, 9.68f, 4.8f, 9.05f)
                curveTo(4.93f, 8.75f, 4.97f, 8.4f, 4.9f, 8.07f)
                curveTo(4.82f, 7.75f, 4.65f, 7.46f, 4.41f, 7.23f)
                lineTo(4.35f, 7.17f)
                curveTo(3.57f, 6.39f, 3.57f, 5.12f, 4.35f, 4.34f)
                curveTo(5.13f, 3.56f, 6.4f, 3.56f, 7.18f, 4.34f)
                lineTo(7.24f, 4.4f)
                curveTo(7.47f, 4.64f, 7.76f, 4.81f, 8.08f, 4.89f)
                curveTo(8.41f, 4.96f, 8.76f, 4.92f, 9.06f, 4.79f)
                curveTo(9.36f, 4.66f, 9.61f, 4.45f, 9.78f, 4.17f)
                curveTo(9.96f, 3.9f, 10.05f, 3.58f, 10.05f, 3.26f)
                verticalLineTo(3.1f)
                curveTo(10.05f, 2f, 10.95f, 1.1f, 12.05f, 1.1f)
                curveTo(13.15f, 1.1f, 14.05f, 2f, 14.05f, 3.1f)
                verticalLineTo(3.19f)
                curveTo(14.06f, 3.87f, 14.47f, 4.48f, 15.1f, 4.75f)
                curveTo(15.4f, 4.88f, 15.75f, 4.92f, 16.08f, 4.85f)
                curveTo(16.4f, 4.77f, 16.69f, 4.6f, 16.92f, 4.36f)
                lineTo(16.98f, 4.3f)
                curveTo(17.76f, 3.52f, 19.03f, 3.52f, 19.81f, 4.3f)
                curveTo(20.59f, 5.08f, 20.59f, 6.35f, 19.81f, 7.13f)
                lineTo(19.75f, 7.19f)
                curveTo(19.51f, 7.42f, 19.34f, 7.71f, 19.26f, 8.03f)
                curveTo(19.19f, 8.36f, 19.23f, 8.71f, 19.36f, 9.01f)
                curveTo(19.49f, 9.31f, 19.7f, 9.56f, 19.98f, 9.73f)
                curveTo(20.25f, 9.91f, 20.57f, 10f, 20.89f, 10f)
                horizontalLineTo(21.05f)
                curveTo(22.15f, 10f, 23.05f, 10.9f, 23.05f, 12f)
                curveTo(23.05f, 13.1f, 22.15f, 14f, 21.05f, 14f)
                horizontalLineTo(20.96f)
                curveTo(20.28f, 14.01f, 19.67f, 14.42f, 19.4f, 15f)
                close()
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

    val Pause: ImageVector by lazy {
        strokeIcon("Pause") {
            path(fill = SolidColor(Color.Black)) {
                // Left rounded bar (x: 6..10, y: 5..19)
                moveTo(7.2f, 5f)
                horizontalLineTo(8.8f)
                curveTo(9.46f, 5f, 10f, 5.54f, 10f, 6.2f)
                verticalLineTo(17.8f)
                curveTo(10f, 18.46f, 9.46f, 19f, 8.8f, 19f)
                horizontalLineTo(7.2f)
                curveTo(6.54f, 19f, 6f, 18.46f, 6f, 17.8f)
                verticalLineTo(6.2f)
                curveTo(6f, 5.54f, 6.54f, 5f, 7.2f, 5f)
                close()
                // Right rounded bar (x: 14..18, y: 5..19)
                moveTo(15.2f, 5f)
                horizontalLineTo(16.8f)
                curveTo(17.46f, 5f, 18f, 5.54f, 18f, 6.2f)
                verticalLineTo(17.8f)
                curveTo(18f, 18.46f, 17.46f, 19f, 16.8f, 19f)
                horizontalLineTo(15.2f)
                curveTo(14.54f, 19f, 14f, 18.46f, 14f, 17.8f)
                verticalLineTo(6.2f)
                curveTo(14f, 5.54f, 14.54f, 5f, 15.2f, 5f)
                close()
            }
        }
    }

    val Expand: ImageVector by lazy {
        strokeIcon("Expand") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top-right corner arrow
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f)
                moveTo(20f, 4f); lineTo(13.5f, 10.5f)
                // Bottom-left corner arrow
                moveTo(10f, 20f); horizontalLineTo(4f); verticalLineTo(14f)
                moveTo(4f, 20f); lineTo(10.5f, 13.5f)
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

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("ChevronLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f)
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

    val Timer: ImageVector by lazy {
        strokeIcon("Timer") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 2.5f); horizontalLineTo(14.5f)
                moveTo(12f, 6f)
                curveTo(16.14f, 6f, 19.5f, 9.36f, 19.5f, 13.5f)
                curveTo(19.5f, 17.64f, 16.14f, 21f, 12f, 21f)
                curveTo(7.86f, 21f, 4.5f, 17.64f, 4.5f, 13.5f)
                curveTo(4.5f, 9.36f, 7.86f, 6f, 12f, 6f)
                close()
                moveTo(12f, 9.5f); verticalLineTo(13.5f); lineTo(14.8f, 15.2f)
            }
        }
    }

    val Swap: ImageVector by lazy {
        strokeIcon("Swap") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 17f); verticalLineTo(5f)
                moveTo(3.5f, 8.5f); lineTo(7f, 5f); lineTo(10.5f, 8.5f)
                moveTo(17f, 7f); verticalLineTo(19f)
                moveTo(13.5f, 15.5f); lineTo(17f, 19f); lineTo(20.5f, 15.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 15f); lineTo(12f, 9f); lineTo(6f, 15f)
            }
        }
    }
}
