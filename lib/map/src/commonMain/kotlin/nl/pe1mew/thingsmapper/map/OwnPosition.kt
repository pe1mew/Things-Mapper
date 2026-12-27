// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.isApproximate
import kotlin.math.PI
import kotlin.math.cos

private const val EQUATOR_M = 40_075_016.7
private const val HALF_CIRCLE = 180.0

// In dp, as drawn in design/gui/map-symbols.svg
private const val TIP = 11f
private const val WING_X = 8f
private const val WING_Y = 9f
private const val NOTCH = 4.5f
private const val DOT = 7f
private const val STROKE = 1.5f
private const val CIRCLE_ALPHA = 0.15f

/** In pixels: how wide the circle is in which the position lies. */
internal fun Fix.radius(camera: Camera): Double =
    (accuracyM ?: 0.0) * camera.scale / (EQUATOR_M * cos(lat * PI / HALF_CIRCLE))

/**
 * An arrow in the direction of travel, or a dot without one, in the circle in which the position lies (FDS-8.1). An
 * approximate position is the circle alone.
 */
internal fun DrawScope.drawPosition(
    fix: Fix,
    camera: Camera,
    colours: MapColours,
) {
    val x = WebMercator.x(fix.lon)
    val y = WebMercator.y(fix.lat)
    val at = Offset(camera.screenX(x, y).toFloat(), camera.screenY(x, y).toFloat())
    val radius = fix.radius(camera).toFloat()
    val density = camera.viewport.density
    val edge = Stroke(STROKE * density)
    if (fix.isApproximate) {
        // A dot would look exact
        drawCircle(colours.own, radius, at, CIRCLE_ALPHA)
        drawCircle(colours.own, radius, at, style = edge)
        return
    }
    if (radius > TIP * density) drawCircle(colours.own, radius, at, CIRCLE_ALPHA)
    val bearing = fix.bearing
    if (bearing == null) {
        drawCircle(colours.own, DOT * density, at)
        drawCircle(colours.surface, DOT * density, at, style = edge)
        return
    }
    withTransform({
        translate(at.x, at.y)
        rotate((bearing + camera.rotationDeg).toFloat(), Offset.Zero)
    }) {
        val arrow = arrow(density)
        drawPath(arrow, colours.own)
        drawPath(arrow, colours.surface, style = edge)
    }
}

private fun arrow(density: Float) =
    Path().apply {
        moveTo(0f, -TIP * density)
        lineTo(WING_X * density, WING_Y * density)
        lineTo(0f, NOTCH * density)
        lineTo(-WING_X * density, WING_Y * density)
        close()
    }
