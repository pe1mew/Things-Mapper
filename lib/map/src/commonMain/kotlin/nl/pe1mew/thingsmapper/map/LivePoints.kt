// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.max

private const val PROVISIONAL_ALPHA = 0.5f

/** After a catch-up of many points the finished picture shows them, a moment later. */
private const val MOST_ON_TOP = 200

/**
 * Draws what the finished picture does not have yet: provisional points, those that came after it, with their
 * lines, and the ring of the newest live point (FDS-8.6). So a new uplink shows on the next frame.
 */
internal fun DrawScope.drawNewer(
    state: MapState,
    symbols: Symbols,
) {
    if (!state.layers.points) return
    // Read, so that a change to the scene draws a frame
    check(state.version >= 0)
    val scene = state.scene.current()
    val data = scene.data
    val first = max(0, data.points.count - MOST_ON_TOP)
    val pictures = state.shown()
    val newer = (first..<data.points.count).filter { i -> pictures.isEmpty() || pictures.any { !it.has(i) } }
    if (newer.isNotEmpty() && state.layers.lines) {
        var line = data.lines.count
        while (line > 0 && data.lines.point[line - 1] >= newer.first()) line--
        val shown = SceneSnapshot(data, emptySet(), scene.version)
        drawIntoCanvas {
            OverlayPainter(symbols).drawLines(shown, state.camera, drawTarget(it), line..<data.lines.count)
        }
    }
    newer.forEach { i ->
        val image = symbols.points[data.points.style[i].toInt()]
        val alpha = if (i in scene.provisional) PROVISIONAL_ALPHA else 1f
        drawImage(image, topLeft = state.camera.place(data.points, i, image.width), alpha = alpha)
    }
    if (state.scene.newest >= 0) {
        val ring = symbols.newestRing
        drawImage(ring, topLeft = state.camera.place(data.points, state.scene.newest, ring.width))
    }
}

private fun Camera.place(
    points: Points,
    point: Int,
    size: Int,
): Offset {
    val x = screenX(points.x[point], points.y[point]).toFloat()
    val y = screenY(points.x[point], points.y[point]).toFloat()
    return Offset(x - size / 2f, y - size / 2f)
}
