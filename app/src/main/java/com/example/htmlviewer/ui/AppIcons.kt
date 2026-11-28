package com.example.htmlviewer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified 24×24 outline icons.
 * Stroke 1.5, round caps/joins, ~2–3 unit margin — closer to SF Symbols / Lucide weight.
 */
object AppIcons {
    private const val Stroke = 1.5f

    private fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = Stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    /** Document with code chevrons — brand mark. */
    val Brand: ImageVector by lazy {
        icon("Brand") {
            // Page
            strokePath {
                moveTo(7f, 3.5f)
                horizontalLineTo(14f)
                lineTo(18.5f, 8f)
                verticalLineTo(19.5f)
                curveTo(18.5f, 20.05f, 18.05f, 20.5f, 17.5f, 20.5f)
                horizontalLineTo(7f)
                curveTo(6.45f, 20.5f, 6f, 20.05f, 6f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(6f, 3.95f, 6.45f, 3.5f, 7f, 3.5f)
                close()
            }
            // Fold
            strokePath {
                moveTo(14f, 3.5f)
                verticalLineTo(8f)
                horizontalLineTo(18.5f)
            }
            // <
            strokePath {
                moveTo(9.75f, 12.75f)
                lineTo(8f, 15f)
                lineTo(9.75f, 17.25f)
            }
            // >
            strokePath {
                moveTo(14.25f, 12.75f)
                lineTo(16f, 15f)
                lineTo(14.25f, 17.25f)
            }
            // /
            strokePath {
                moveTo(12.65f, 12.5f)
                lineTo(11.35f, 17.5f)
            }
        }
    }

    /** Single HTML file. */
    val HtmlFile: ImageVector by lazy {
        icon("HtmlFile") {
            strokePath {
                moveTo(7f, 3.5f)
                horizontalLineTo(14f)
                lineTo(18.5f, 8f)
                verticalLineTo(19.5f)
                curveTo(18.5f, 20.05f, 18.05f, 20.5f, 17.5f, 20.5f)
                horizontalLineTo(7f)
                curveTo(6.45f, 20.5f, 6f, 20.05f, 6f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(6f, 3.95f, 6.45f, 3.5f, 7f, 3.5f)
                close()
            }
            strokePath {
                moveTo(14f, 3.5f)
                verticalLineTo(8f)
                horizontalLineTo(18.5f)
            }
            strokePath {
                moveTo(9f, 12.25f)
                horizontalLineTo(15f)
            }
            strokePath {
                moveTo(9f, 15.25f)
                horizontalLineTo(13.25f)
            }
        }
    }

    /** Folder. */
    val Folder: ImageVector by lazy {
        icon("Folder") {
            strokePath {
                moveTo(3.5f, 7.5f)
                curveTo(3.5f, 6.95f, 3.95f, 6.5f, 4.5f, 6.5f)
                horizontalLineTo(9.2f)
                lineTo(11.2f, 8.75f)
                horizontalLineTo(19.5f)
                curveTo(20.05f, 8.75f, 20.5f, 9.2f, 20.5f, 9.75f)
                verticalLineTo(18.5f)
                curveTo(20.5f, 19.05f, 20.05f, 19.5f, 19.5f, 19.5f)
                horizontalLineTo(4.5f)
                curveTo(3.95f, 19.5f, 3.5f, 19.05f, 3.5f, 18.5f)
                verticalLineTo(7.5f)
                close()
            }
        }
    }

    /** Removable USB / flash drive. */
    val UsbDrive: ImageVector by lazy {
        icon("UsbDrive") {
            // Connector
            strokePath {
                moveTo(9.5f, 3f)
                horizontalLineTo(14.5f)
                verticalLineTo(7f)
                horizontalLineTo(9.5f)
                close()
            }
            // Body
            strokePath {
                moveTo(8f, 7f)
                horizontalLineTo(16f)
                verticalLineTo(18f)
                curveTo(16f, 19.1f, 15.1f, 20f, 14f, 20f)
                horizontalLineTo(10f)
                curveTo(8.9f, 20f, 8f, 19.1f, 8f, 18f)
                close()
            }
            // Pins
            strokePath {
                moveTo(11f, 4.25f)
                verticalLineTo(5.75f)
            }
            strokePath {
                moveTo(13f, 4.25f)
                verticalLineTo(5.75f)
            }
            // Detail line on body
            strokePath {
                moveTo(10.5f, 11f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            strokePath {
                moveTo(9.25f, 5.75f)
                lineTo(15.5f, 12f)
                lineTo(9.25f, 18.25f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(16.694f, 3.5f, 20.5f, 7.306f, 20.5f, 12f)
                curveTo(20.5f, 16.694f, 16.694f, 20.5f, 12f, 20.5f)
                curveTo(7.306f, 20.5f, 3.5f, 16.694f, 3.5f, 12f)
                curveTo(3.5f, 7.306f, 7.306f, 3.5f, 12f, 3.5f)
                close()
            }
            strokePath {
                moveTo(12f, 11f)
                verticalLineTo(16.25f)
            }
            strokePath {
                moveTo(12f, 7.75f)
                verticalLineTo(8.0f)
            }
        }
    }

    val EmptyFolder: ImageVector by lazy {
        icon("EmptyFolder") {
            strokePath {
                moveTo(3.5f, 7.5f)
                curveTo(3.5f, 6.95f, 3.95f, 6.5f, 4.5f, 6.5f)
                horizontalLineTo(9.2f)
                lineTo(11.2f, 8.75f)
                horizontalLineTo(19.5f)
                curveTo(20.05f, 8.75f, 20.5f, 9.2f, 20.5f, 9.75f)
                verticalLineTo(18.5f)
                curveTo(20.5f, 19.05f, 20.05f, 19.5f, 19.5f, 19.5f)
                horizontalLineTo(4.5f)
                curveTo(3.95f, 19.5f, 3.5f, 19.05f, 3.5f, 18.5f)
                verticalLineTo(7.5f)
                close()
            }
            strokePath {
                moveTo(9f, 14.25f)
                horizontalLineTo(15f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            strokePath {
                moveTo(15.5f, 5.75f)
                lineTo(9.25f, 12f)
                lineTo(15.5f, 18.25f)
            }
        }
    }

    val ArrowForward: ImageVector by lazy {
        icon("ArrowForward") {
            strokePath {
                moveTo(8.5f, 5.75f)
                lineTo(14.75f, 12f)
                lineTo(8.5f, 18.25f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
            }
            strokePath {
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            strokePath {
                moveTo(19.5f, 12f)
                curveTo(19.5f, 16.142f, 16.142f, 19.5f, 12f, 19.5f)
                curveTo(7.858f, 19.5f, 4.5f, 16.142f, 4.5f, 12f)
                curveTo(4.5f, 7.858f, 7.858f, 4.5f, 12f, 4.5f)
                curveTo(14.761f, 4.5f, 17.17f, 5.992f, 18.45f, 8.25f)
            }
            strokePath {
                moveTo(19.5f, 4.5f)
                verticalLineTo(8.5f)
                horizontalLineTo(15.5f)
            }
        }
    }
}
