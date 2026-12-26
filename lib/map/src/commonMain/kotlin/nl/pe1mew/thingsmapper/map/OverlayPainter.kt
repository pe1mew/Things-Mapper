// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.toArgb
import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal const val VALUES_PER_LINE = 4

/** So many lines are drawn between two looks at whether the picture is still wanted. */
private const val LINES_AT_ONCE = 500

/** Of more lines than this a draft leaves some out, evenly: 20 000 take a Raspberry Pi 3B a second. */
private const val DRAFT_LINES = 5000

/** So many times as wide as the line itself is the one below it that makes its edge. */
private const val EDGED = 2f

/** The track in dp: wide enough to be seen under the lines, and narrower than a point. */
private const val TRACK_WIDTH = 3f

/** Points in the same square of this many dp count as one: the newest covers the others. */
private const val CELL = 2f

/** What of the scene is drawn. */
public data class MapLayers(
    val points: Boolean = true,
    val lines: Boolean = true,
    val gateways: Boolean = true,
    val track: Boolean = true,
)

/**
 * Draws the track, lines, gateways and points into a picture, away from the frames of the screen: for 20 000 of each
 * this takes longer than a frame may take, while moving the finished picture takes 3 ms on a Raspberry Pi 3B
 * (ADR-0003). While the map moves this makes a draft: a wide picture of low resolution with lines of one pixel, not
 * smoothed, and of very many lines only a part.
 */
internal class OverlayPainter(
    private val symbols: Symbols,
    private val layers: MapLayers = MapLayers(),
    private val draft: Boolean = false,
    private val captions: Captions = Captions(),
    /** Throws when the picture is no longer wanted. */
    private val stillWanted: () -> Unit = {},
) {
    fun paint(
        scene: SceneSnapshot,
        camera: Camera,
        markers: Markers = Markers(scene.data.gateways, camera.zoom),
    ): Overlay {
        val wider = if (draft) camera.forDraft() else camera.forSharp()
        val image = picture(wider.viewport.width, wider.viewport.height) { draw(scene, markers, wider, drawTarget(it)) }
        return Overlay(image, wider, scene, markers, Looks(layers, symbols.colours))
    }

    private fun draw(
        scene: SceneSnapshot,
        markers: Markers,
        camera: Camera,
        target: DrawTarget,
    ) {
        if (layers.track) drawTrack(scene.data.track, camera, target)
        if (layers.lines) {
            val count = scene.data.lines.count
            val step = if (draft) 1 + (count - 1).coerceAtLeast(0) / DRAFT_LINES else 1
            drawLines(scene, camera, target, 0..<count step step)
        }
        if (layers.gateways) {
            MarkerPainter(symbols, captions).draw(scene.data.gateways, markers.all, camera, target)
        }
        if (layers.points) drawPoints(scene, camera, target)
    }

    /** The track [from] one of its corners on. It has its full width in a draft too: it has few pieces. */
    fun drawTrack(
        track: Track,
        camera: Camera,
        target: DrawTarget,
        from: Int = 0,
    ) {
        val segments = FloatArray(max(0, track.count - from) * VALUES_PER_LINE)
        var n = 0
        for (i in max(1, from)..<track.count) {
            if (track.starts[i]) continue
            val at = n * VALUES_PER_LINE
            segments[at] = camera.screenX(track.x[i - 1], track.y[i - 1]).toFloat()
            segments[at + 1] = camera.screenY(track.x[i - 1], track.y[i - 1]).toFloat()
            segments[at + 2] = camera.screenX(track.x[i], track.y[i]).toFloat()
            segments[at + VALUES_PER_LINE - 1] = camera.screenY(track.x[i], track.y[i]).toFloat()
            if (camera.viewport.touches(segments, at)) n++
        }
        val width = TRACK_WIDTH * camera.viewport.density
        target.drawLines(segments, n, symbols.colours.track.toArgb(), width, hasRoundEnds = true)
    }

    fun drawLines(
        scene: SceneSnapshot,
        camera: Camera,
        target: DrawTarget,
        which: Iterable<Int>,
    ) {
        val lines = scene.data.lines
        val points = scene.data.points
        val gateways = scene.data.gateways
        val segments = FloatArray(LINES_AT_ONCE * VALUES_PER_LINE)
        val width = if (draft) 0f else camera.viewport.density
        LevelClass.entries.forEach { level ->
            var n = 0
            for (i in which) {
                val point = lines.point[i]
                if (lines.level[i].toInt() != level.ordinal || scene.isProvisional(point)) continue
                if (n == LINES_AT_ONCE) {
                    stillWanted()
                    drawLines(segments, n, level, width, target)
                    n = 0
                }
                val x1 = points.x[point]
                val y1 = points.y[point]
                val x2 = gateways.x[lines.gateway[i]]
                val y2 = gateways.y[lines.gateway[i]]
                val at = n * VALUES_PER_LINE
                segments[at] = camera.screenX(x1, y1).toFloat()
                segments[at + 1] = camera.screenY(x1, y1).toFloat()
                segments[at + 2] = camera.screenX(x2, y2).toFloat()
                segments[at + VALUES_PER_LINE - 1] = camera.screenY(x2, y2).toFloat()
                if (camera.viewport.touches(segments, at)) n++
            }
            drawLines(segments, n, level, width, target)
        }
    }

    private fun drawLines(
        segments: FloatArray,
        count: Int,
        level: LevelClass,
        width: Float,
        target: DrawTarget,
    ) {
        symbols.colours.edge(level)?.toArgb()?.let {
            if (width > 0) {
                target.drawLines(segments, count, it, EDGED * width)
            } else {
                target.drawLines(besides(segments, count), count, it, width)
            }
        }
        target.drawLines(segments, count, level.colour().toArgb(), width)
    }

    /** The same lines one pixel below or to the right: for a draft, where a wide line takes too long. */
    private fun besides(
        segments: FloatArray,
        count: Int,
    ): FloatArray {
        val moved = segments.copyOf(count * VALUES_PER_LINE)
        for (at in moved.indices step VALUES_PER_LINE) {
            val isFlat = abs(moved[at + 2] - moved[at]) > abs(moved[at + VALUES_PER_LINE - 1] - moved[at + 1])
            val first = if (isFlat) at + 1 else at
            moved[first]++
            moved[first + 2]++
        }
        return moved
    }

    private fun Viewport.touches(
        line: FloatArray,
        at: Int,
    ): Boolean {
        val x1 = line[at]
        val y1 = line[at + 1]
        val x2 = line[at + 2]
        val y2 = line[at + VALUES_PER_LINE - 1]
        return max(x1, x2) >= 0 && min(x1, x2) <= width && max(y1, y2) >= 0 && min(y1, y2) <= height
    }

    /** From new to old, to leave out what a newer point covers; then drawn from old to new. */
    fun drawPoints(
        scene: SceneSnapshot,
        camera: Camera,
        target: DrawTarget,
        only: IntArray? = null,
    ) {
        val points = scene.data.points
        val count = only?.size ?: points.count
        val centres = FloatArray(2 * count)
        val styles = ByteArray(count)
        val cells = Cells(camera.viewport)
        var first = count
        for (earlier in listOf(false, true)) {
            for (k in count - 1 downTo 0) {
                val i = only?.get(k) ?: k
                val isEarlier = PointStyle.look(points.style[i].toInt()) == PointLook.EARLIER_SESSION
                if (isEarlier != earlier || scene.isProvisional(i)) continue
                val x = camera.screenX(points.x[i], points.y[i]).toFloat()
                val y = camera.screenY(points.x[i], points.y[i]).toFloat()
                if (camera.viewport.shows(x, y) && cells.take(x, y)) {
                    first--
                    centres[2 * first] = x
                    centres[2 * first + 1] = y
                    styles[first] = points.style[i]
                }
            }
        }
        target.drawSymbols(
            centres.copyOfRange(2 * first, centres.size),
            styles.copyOfRange(first, styles.size),
            count - first,
            symbols.points,
        )
    }

    private fun Viewport.shows(
        x: Float,
        y: Float,
    ) = x >= 0 && x < width && y >= 0 && y < height

    /** Which squares of the screen already have a point. */
    private class Cells(
        view: Viewport,
    ) {
        private val size = CELL * view.density
        private val columns = (view.width / size).toInt() + 1
        private val taken = BooleanArray(columns * ((view.height / size).toInt() + 1))

        fun take(
            x: Float,
            y: Float,
        ): Boolean {
            val cell = (y / size).toInt() * columns + (x / size).toInt()
            return !taken[cell].also { taken[cell] = true }
        }
    }
}
