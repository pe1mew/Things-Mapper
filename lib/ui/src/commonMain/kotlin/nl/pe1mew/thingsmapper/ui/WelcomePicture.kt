// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.LevelClass

/** What the app makes: a drive, coloured by the signal, with the gateways that heard it (04 GUI design, SCR-01). */
@Composable
internal fun WelcomePicture() =
    Canvas(Modifier.fillMaxWidth().aspectRatio(WIDTH / HEIGHT).clip(RoundedCornerShape(12.dp))) {
        // The map is as light by night as by day, as the tiles themselves are
        scale(size.width / WIDTH, Offset.Zero) {
            drawRect(LAND, size = Size(WIDTH, HEIGHT))
            for ((path, colour, line) in layers) draw(path, colour, line)
            for ((place, colour) in gateways) {
                drawLine(colour, NOW, place, 2f)
                translate(place.x, place.y) {
                    draw(DIAMOND, colour)
                    draw(DIAMOND, INK, OUTLINE)
                }
            }
            for ((place, colour) in points) {
                drawCircle(colour, POINT, place)
                drawCircle(INK, POINT, place, style = Stroke(1f))
            }
            drawCircle(INK, RING, NOW, style = Stroke(2f))
        }
    }

private fun DrawScope.draw(
    path: String,
    colour: Color,
    line: Float? = null,
) = drawPath(PathParser().parsePathString(path).toPath(), colour, style = line?.let { Stroke(it) } ?: Fill)

private const val WIDTH = 328f
private const val HEIGHT = 156f
private const val DIAMOND = "M0 -7L7 0L0 7L-7 0Z"
private const val STREETS =
    "M0 19L328 31M256 0L312 156M0 86L328 86M26 0L66 156M0 34L328 42M0 73L328 81M0 109L328 117M0 140L328 148" +
        "M131 0L171 156M180 0L220 156M295 0L335 156"
private const val ROADS = "M0 47L328 62M79 0L197 156M0 125L328 103"
private const val WATER = "M0 134C98 122 164 156 328 140V156H0Z"
private const val PARK =
    "M212 68H282A7 7 0 0 1 289 75V89A7 7 0 0 1 282 96H212A7 7 0 0 1 205 89V75A7 7 0 0 1 212 68Z"
private const val THIN = 2.1f
private const val THICK = 4.9f
private const val OUTLINE = 1.5f
private const val POINT = 6f
private const val RING = 10f
private val layers =
    listOf(
        Triple(WATER, Color(0xFFCFE3EE), null),
        Triple(PARK, Color(0xFFDCEBDC), null),
        Triple(STREETS, Color(0xFFDDE1E5), THIN),
        Triple(ROADS, Color(0xFFC7CCD1), THICK),
    )
private val LAND = Color(0xFFEEF1F4)
private val INK = Color(0xFF1B1F23)
private val RED = LevelClass.RED.colour
private val ORANGE = LevelClass.ORANGE.colour
private val NOW = Offset(174f, 86f)
private val gateways = listOf(Offset(276f, 32f) to RED, Offset(54f, 34f) to ORANGE)
private val points =
    listOf(LevelClass.GREEN, LevelClass.GREEN, LevelClass.YELLOW, LevelClass.YELLOW, LevelClass.ORANGE)
        .mapIndexed { index, level -> Offset(42f + 22 * index, 136f - 8 * index) to level.colour } +
        listOf(Offset(152f, 95f) to ORANGE, NOW to RED)
