// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.math.ceil

/** Colours of the map that differ between day and night (04 GUI design, section 2.1). */
public enum class MapColours(
    outline: Long,
    neutral: Long,
    surface: Long,
    own: Long,
    track: Long,
    /** Levels whose lines are hard to see on the map without an edge. */
    private val faint: Set<LevelClass> = emptySet(),
) {
    DAY(outline = 0xFF1B1F23, neutral = 0xFF6B7280, surface = 0xFFFFFFFF, own = 0xFF0E7C86, track = 0xFF8A93A0),
    NIGHT(
        outline = 0xFFE6E8EB,
        neutral = 0xFF9AA1AA,
        surface = 0xFF1C1F24,
        own = 0xFF5FD3D9,
        track = 0xFF79828E,
        faint = setOf(LevelClass.BLUE, LevelClass.UNKNOWN),
    ),
    ;

    internal val outline = Color(outline)
    internal val neutral = Color(neutral)
    internal val surface = Color(surface)

    /** The own position. */
    internal val own = Color(own)

    /** Faint, and none of the colours of the levels (FDS-8.7). */
    internal val track = Color(track)

    /** The colour of the thin edge along a line of this level; null for none. */
    internal fun edge(level: LevelClass): Color? = outline.takeIf { level in faint }
}

internal fun LevelClass.colour() = Color(rgb).copy(alpha = 1f)

// Radii and widths in dp, as drawn in design/gui/map-symbols.svg; a radius goes to the middle of a stroke
private const val POINT = 6f
private const val EARLIER_POINT = 4f
private const val THIN = 1f
private const val LATE_STROKE = 1.7f
private const val DASH = 2.4f
private const val GAP = 2.3f
private const val RING = 5f
private const val RING_STROKE = 3f
private const val RING_OUTLINE = 4.4f
private const val NEWEST = 10f
private const val NEWEST_STROKE = 2f
private const val GATEWAY = 7f
private const val GATEWAY_STROKE = 1.5f

/** For the outer half of a stroke and smooth edges. */
private const val ROOM = 2f

/** The symbols of the map (design/gui/map-symbols.svg), each drawn once and then copied to its places. */
internal class Symbols(
    val colours: MapColours,
    private val density: Float,
    /** Null where nothing is written. */
    val texts: Texts? = null,
) {
    /** By the number of [PointStyle]. */
    val points: List<ImageBitmap> =
        List(PointStyle.count) { point(PointStyle.level(it).colour(), PointStyle.look(it)) }

    /** By the number of the level class; the last one is a gateway without the latest uplink. */
    val gateways: List<ImageBitmap> =
        LevelClass.entries.map { gateway(it.colour(), colours.outline) } + gateway(colours.surface, colours.neutral)

    val newestRing: ImageBitmap = picture(NEWEST) { circle(NEWEST, stroke(colours.outline, NEWEST_STROKE)) }

    private fun point(
        colour: Color,
        look: PointLook,
    ) = picture(POINT) {
        when (look) {
            PointLook.LIVE -> {
                circle(POINT, fill(colour))
                circle(POINT, stroke(colours.outline, THIN))
            }

            PointLook.LATE -> {
                val dashes = PathEffect.dashPathEffect(floatArrayOf(DASH * density, GAP * density))
                circle(POINT, fill(colour))
                circle(POINT, stroke(colours.outline, LATE_STROKE).apply { pathEffect = dashes })
            }

            PointLook.PACKET_BROKER_ONLY -> {
                circle(RING, stroke(colours.outline, RING_OUTLINE))
                circle(RING, stroke(colour, RING_STROKE))
            }

            PointLook.EARLIER_SESSION -> {
                circle(EARLIER_POINT, fill(colour))
                circle(EARLIER_POINT, stroke(colours.neutral, THIN))
            }
        }
    }

    private fun gateway(
        fill: Color,
        outline: Color,
    ) = picture(GATEWAY) {
        val r = GATEWAY * density
        val diamond =
            Path().apply {
                moveTo(centre.x, centre.y - r)
                lineTo(centre.x + r, centre.y)
                lineTo(centre.x, centre.y + r)
                lineTo(centre.x - r, centre.y)
                close()
            }
        canvas.drawPath(diamond, fill(fill))
        canvas.drawPath(diamond, stroke(outline, GATEWAY_STROKE))
    }

    private fun picture(
        radiusDp: Float,
        draw: Pen.() -> Unit,
    ): ImageBitmap {
        val px = 2 * ceil((radiusDp + ROOM) * density).toInt()
        return picture(px, px) { Pen(it, Offset(px / 2f, px / 2f)).draw() }
    }

    private fun fill(colour: Color) =
        Paint().apply {
            color = colour
            isAntiAlias = true
        }

    private fun stroke(
        colour: Color,
        widthDp: Float,
    ) = fill(colour).apply {
        style = PaintingStyle.Stroke
        strokeWidth = widthDp * density
    }

    private inner class Pen(
        val canvas: Canvas,
        val centre: Offset,
    ) {
        fun circle(
            radiusDp: Float,
            paint: Paint,
        ) = canvas.drawCircle(centre, radiusDp * density, paint)
    }
}
