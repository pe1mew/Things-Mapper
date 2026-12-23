// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

private const val PROVISIONAL_ALPHA = 0.5f

/** After a catch-up of many points or lines the finished picture shows them, a moment later. */
private const val MOST_ON_TOP = 200

/**
 * Draws what the finished pictures do not have yet: points that came later or were provisional, new lines, other
 * colours of gateways, and the ring of the newest live point (FDS-8.6). So a new uplink shows on the next frame,
 * and the pictures need not be drawn again for it. New lines lie over older points until they are.
 */
internal fun DrawScope.drawNewer(
    state: MapState,
    symbols: Symbols,
) {
    val news = state.news(symbols)
    val data = news.scene.data
    // As thin as in a draft while the map moves
    val painter = OverlayPainter(symbols, draft = !state.rests)
    drawIntoCanvas {
        val shown = SceneSnapshot(data, emptySet(), news.scene.version)
        if (news.lines.isNotEmpty()) painter.drawLines(shown, state.camera, drawTarget(it), news.lines)
    }
    if (state.layers.gateways) news.gateways.forEach { drawGateway(it, news.scene, state, painter, symbols) }
    if (!state.layers.points) return
    news.points.forEach { i ->
        val image = symbols.points[data.points.style[i].toInt()]
        val alpha = if (i in news.scene.provisional) PROVISIONAL_ALPHA else 1f
        drawImage(image, topLeft = state.camera.place(data.points, i, image.width), alpha = alpha)
    }
    if (state.scene.newest >= 0) {
        val ring = symbols.newestRing
        drawImage(ring, topLeft = state.camera.place(data.points, state.scene.newest, ring.width))
    }
}

/** What the finished pictures do not have; found once, and good until the scene or the pictures change. */
internal class News(
    val scene: SceneSnapshot,
    private val pictures: List<Overlay>,
    private val layers: MapLayers,
    /** In world coordinates: symbols further apart than this do not touch, however the map is turned. */
    private val reach: Double,
) {
    /** A gateway with another colour, and the gateways and points that touch it. */
    internal class Place(
        val gateway: Int,
        val gateways: IntArray,
        val points: IntArray,
    )

    val points: List<Int> = scene.data.pointsMissingFrom(pictures)
    val lines: List<Int> = if (layers.lines) scene.data.linesMissingFrom(pictures, points) else emptyList()
    val gateways: List<Place> =
        scene.data.run {
            gatewaysChangedSince(pictures, this@News.lines).map {
                val x = gateways.x[it]
                val y = gateways.y[it]
                Place(
                    it,
                    gateways.x.near(x, gateways.y, y, gateways.count),
                    points.x.near(x, points.y, y, points.count),
                )
            }
        }

    fun isFor(
        version: Int,
        pictures: List<Overlay>,
        layers: MapLayers,
        reach: Double,
    ) = scene.version == version && this.pictures == pictures && this.layers == layers && this.reach == reach

    private fun DoubleArray.near(
        x: Double,
        ys: DoubleArray,
        y: Double,
        count: Int,
    ): IntArray {
        var found = IntArray(FEW)
        var n = 0
        for (i in 0..<count) {
            if (abs(this[i] - x) > reach || abs(ys[i] - y) > reach) continue
            if (n == found.size) found = found.copyOf(2 * n)
            found[n++] = i
        }
        return found.copyOf(n)
    }

    private companion object {
        const val FEW = 16
    }
}

private fun MapState.news(symbols: Symbols): News {
    // Read, so that a change to the scene draws a frame
    check(version >= 0)
    val now = scene.current()
    val pictures = shown()
    // For the smallest scale of this zoom level, so that zooming does not need another search on every frame
    val scale = camera.copy(zoom = floor(camera.zoom)).scale
    val reach = (symbols.gateways.first().width + symbols.points.first().width) / scale
    news?.takeIf { it.isFor(now.version, pictures, layers, reach) }?.let { return it }
    return News(now, pictures, layers, reach).also { news = it }
}

private fun SceneData.pointsMissingFrom(pictures: List<Overlay>): List<Int> {
    val first = max(0, points.count - MOST_ON_TOP)
    return (first..<points.count).filter { i -> pictures.isEmpty() || pictures.any { !it.has(i) } }
}

/** The lines that came later, and those of the missing points. */
private fun SceneData.linesMissingFrom(
    pictures: List<Overlay>,
    missing: List<Int>,
): List<Int> {
    val drawn = pictures.minOfOrNull { it.scene.data.lines.count } ?: lines.count
    val later = max(drawn, lines.count - MOST_ON_TOP)
    val firstPoint = missing.firstOrNull() ?: points.count
    var first = later
    while (first > 0 && lines.point[first - 1] >= firstPoint) first--
    val wanted = missing.toSet()
    return (first..<lines.count).filter { it >= later || lines.point[it] in wanted }
}

/** Gateways that are new or have another colour, and those at the end of a line that is drawn on top. */
private fun SceneData.gatewaysChangedSince(
    pictures: List<Overlay>,
    newLines: List<Int>,
): List<Int> {
    val ends = newLines.mapTo(mutableSetOf()) { lines.gateway[it] }
    val now = gateways
    return (0..<now.count).filter { i ->
        i in ends ||
            pictures.any {
                it.scene.data.gateways
                    .run { i >= count || level[i] != now.level[i] }
            }
    }
}

/** Draws the place of a gateway again, with the other gateways and the points that lie there: points stay on top. */
private fun DrawScope.drawGateway(
    place: News.Place,
    scene: SceneSnapshot,
    state: MapState,
    painter: OverlayPainter,
    symbols: Symbols,
) {
    val camera = state.camera
    val size = symbols.gateways.first().width
    val at = camera.place(scene.data.gateways, place.gateway, size)
    val left = at.x.roundToInt()
    val top = at.y.roundToInt()
    val isOnMap = left > -size && left < this.size.width && top > -size && top < this.size.height
    if (!isOnMap) return

    // A small map of this place only, with room around it for symbols that reach into it
    val room = max(size, symbols.points.first().width)
    val side = size + 2 * room
    val x = left + size / 2.0
    val y = top + size / 2.0
    val here = Viewport(side, side, camera.viewport.density)
    val small = camera.copy(x = camera.worldX(x, y), y = camera.worldY(x, y), viewport = here)
    withTransform({
        clipRect(left.toFloat(), top.toFloat(), (left + size).toFloat(), (top + size).toFloat())
        translate((left - room).toFloat(), (top - room).toFloat())
    }) {
        drawIntoCanvas {
            val target = drawTarget(it)
            painter.drawGateways(scene.data.gateways, small, target, place.gateways)
            if (state.layers.points) painter.drawPoints(scene, small, target, place.points)
        }
    }
}

private fun Camera.place(
    gateways: Gateways,
    gateway: Int,
    size: Int,
): Offset {
    val x = screenX(gateways.x[gateway], gateways.y[gateway]).toFloat()
    val y = screenY(gateways.x[gateway], gateways.y[gateway]).toFloat()
    return Offset(x - size / 2f, y - size / 2f)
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
