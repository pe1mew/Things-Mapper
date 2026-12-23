// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.math.max
import kotlin.math.min

internal const val VALUES_PER_LINE = 4

/** So many lines are drawn between two looks at whether the picture is still wanted. */
private const val LINES_AT_ONCE = 500

/** Of more lines than this a draft leaves some out, evenly: 20 000 take a Raspberry Pi 3B a second. */
private const val DRAFT_LINES = 5000

/** Points in the same square of this many dp count as one: the newest covers the others. */
private const val CELL = 2f

/** What of the scene is drawn. */
public data class MapLayers(
    val points: Boolean = true,
    val lines: Boolean = true,
    val gateways: Boolean = true,
)

/**
 * Draws lines, gateways and points into a picture, away from the frames of the screen: for 20 000 of each this
 * takes longer than a frame may take, while moving the finished picture takes 3 ms on a Raspberry Pi 3B (ADR-0003).
 * While the map moves this makes a draft: a wide picture of low resolution with lines of one pixel, not smoothed,
 * and of very many lines only a part.
 */
internal class OverlayPainter(
    private val symbols: Symbols,
    private val layers: MapLayers = MapLayers(),
    private val draft: Boolean = false,
    /** Throws when the picture is no longer wanted. */
    private val stillWanted: () -> Unit = {},
) {
    fun paint(
        scene: SceneSnapshot,
        camera: Camera,
    ): Overlay {
        val wider = if (draft) camera.forDraft() else camera.forSharp()
        val image = ImageBitmap(wider.viewport.width, wider.viewport.height)
        draw(scene, wider, drawTarget(Canvas(image)))
        return Overlay(image.finished(), wider, scene, layers)
    }

    fun draw(
        scene: SceneSnapshot,
        camera: Camera,
        target: DrawTarget,
    ) {
        if (layers.lines) drawLines(scene, camera, target, 0..<scene.data.lines.count)
        if (layers.gateways) drawGateways(scene.data.gateways, camera, target)
        if (layers.points) drawPoints(scene, camera, target)
    }

    fun drawLines(
        scene: SceneSnapshot,
        camera: Camera,
        target: DrawTarget,
        range: IntRange,
    ) {
        val lines = scene.data.lines
        val points = scene.data.points
        val gateways = scene.data.gateways
        val segments = FloatArray(LINES_AT_ONCE * VALUES_PER_LINE)
        val width = if (draft) 0f else camera.viewport.density
        val step = if (draft) 1 + (range.count() - 1).coerceAtLeast(0) / DRAFT_LINES else 1
        LevelClass.entries.forEach { level ->
            var n = 0
            for (i in range step step) {
                val point = lines.point[i]
                if (lines.level[i].toInt() != level.ordinal || scene.isProvisional(point)) continue
                if (n == LINES_AT_ONCE) {
                    stillWanted()
                    target.drawLines(segments, n, level.colour().toArgb(), width)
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
            target.drawLines(segments, n, level.colour().toArgb(), width)
        }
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

    private fun drawGateways(
        gateways: Gateways,
        camera: Camera,
        target: DrawTarget,
    ) {
        val centres = FloatArray(2 * gateways.count)
        val looks = ByteArray(gateways.count)
        var n = 0
        for (i in 0..<gateways.count) {
            centres[2 * n] = camera.screenX(gateways.x[i], gateways.y[i]).toFloat()
            centres[2 * n + 1] = camera.screenY(gateways.x[i], gateways.y[i]).toFloat()
            val level = gateways.level[i]
            looks[n] = if (level == EARLIER) symbols.gateways.lastIndex.toByte() else level
            if (camera.viewport.shows(centres[2 * n], centres[2 * n + 1])) n++
        }
        target.drawSymbols(centres, looks, n, symbols.gateways)
    }

    /** From new to old, to leave out what a newer point covers; then drawn from old to new. */
    private fun drawPoints(
        scene: SceneSnapshot,
        camera: Camera,
        target: DrawTarget,
    ) {
        val points = scene.data.points
        val centres = FloatArray(2 * points.count)
        val styles = ByteArray(points.count)
        val cells = Cells(camera.viewport)
        var first = points.count
        for (earlier in listOf(false, true)) {
            for (i in points.count - 1 downTo 0) {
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
            points.count - first,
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
