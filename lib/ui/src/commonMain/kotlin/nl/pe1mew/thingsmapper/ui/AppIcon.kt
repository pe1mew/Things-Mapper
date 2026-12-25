// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/** The icon of the app as `design/gui/app-icon-master.svg` draws it, of which the inner 72 of 108 units show. */
@Composable
internal fun AppIcon(modifier: Modifier = Modifier) =
    Canvas(modifier) {
        val unit = size.minDimension / SHOWN
        scale(unit, Offset.Zero) {
            translate(-EDGE, -EDGE) {
                drawRect(night, size = Size(WHOLE, WHOLE))
                drawCircle(land, LAND_RADIUS, middle)
                for ((radius, width) in rings) drawCircle(ring, radius, middle, style = Stroke(width))
                val dashes = PathEffect.dashPathEffect(floatArrayOf(DASH, GAP))
                drawPath(ahead, faint, style = Stroke(DASHED, pathEffect = dashes))
                drawPath(driven, amber, style = Stroke(DRIVEN))
                drawPath(pin, land, style = Stroke(PIN_EDGE, join = StrokeJoin.Round))
                drawPath(pin, Color.White, style = Stroke(PIN, join = StrokeJoin.Round))
                for (wave in waves) drawPath(wave, amber, style = Stroke(WAVE, cap = StrokeCap.Round))
            }
        }
    }

private fun path(lines: String): Path = PathParser().parsePathString(lines).toPath()

private const val WHOLE = 108f
private const val SHOWN = 72f
private const val EDGE = 18f
private const val LAND_RADIUS = 81.88f
private const val DASH = 5f
private const val GAP = 4f
private const val DASHED = 1.8f
private const val DRIVEN = 4f
private const val PIN = 4.3f
private const val PIN_EDGE = 8.4f
private const val WAVE = 3.2f

private val night = Color(0xFF13203D)
private val land = Color(0xFF1F3059)
private val ring = Color(0xFF2B3F70)
private val faint = Color(0xFF7F93C4)
private val amber = Color(0xFFFFB020)
private val middle = Offset(78f, 140f)

/** Radius and width. */
private val rings = listOf(44.88f to 1.3f, 49.88f to 1.3f, 54.88f to 1.3f, 77.88f to 1.3f, 67.88f to 12f)
private val ahead = path("M60.77 74.34A67.88 67.88 0 0 1 141.50 116.00")
private val driven = path("M11.01 129.03A67.88 67.88 0 0 1 54.00 76.50")
private val pin =
    path("M43.77 51.39A10.23 10.23 0 0 1 64.23 51.39C64.23 61.62 54 76.5 54 76.5C54 76.5 43.77 61.62 43.77 51.39Z")
private val waves =
    listOf(
        path("M47.73 35.87A16.74 16.74 0 0 1 67.54 41.55"),
        path("M45.57 30.52A22.51 22.51 0 0 1 72.21 38.16"),
        path("M43.41 25.18A28.27 28.27 0 0 1 76.87 34.77"),
    )
