// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

private const val PROVISIONAL_ALPHA = 0.5f

/** The symbols of a gateway and a point together, in dp; at least as wide as `News.reach`. */
private const val LEAST_REACH = 26f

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
        val done =
            if (i in news.scene.provisional) {
                state.scene.slides
                    .done(i, state.slideScale)
                    .toFloat()
            } else {
                1f
            }
        val alpha = PROVISIONAL_ALPHA + (1 - PROVISIONAL_ALPHA) * done
        drawImage(image, topLeft = state.camera.place(data.points, i, image.width), alpha = alpha)
    }
    if (state.scene.newest >= 0) {
        val ring = symbols.newestRing
        drawImage(ring, topLeft = state.camera.place(data.points, state.scene.newest, ring.width))
    }
}

/** Under the pictures, because the track lies below all else: what came after they were drawn (FDS-8.7). */
internal fun DrawScope.drawTrackEnd(
    state: MapState,
    symbols: Symbols,
) {
    if (!state.layers.track || state.steps < 0) return
    val track =
        state.scene
            .current()
            .data.track
    val drawn = state.shown().minOfOrNull { it.scene.data.track.count } ?: 0
    // The last corner of the pictures may have moved on since
    val from = max(drawn - 1, track.count - MOST_ON_TOP)
    val painter = OverlayPainter(symbols)
    drawIntoCanvas { painter.drawTrack(track, state.camera, drawTarget(it), from) }
}

/** What the finished pictures do not have; found once, and good until the scene or the pictures change. */
internal class News(
    val scene: SceneSnapshot,
    private val pictures: List<Overlay>,
    private val layers: MapLayers,
    /** In world coordinates: symbols further apart than this do not touch, however the map is turned. */
    private val reach: Double,
) {
    /** A symbol with another colour, and the symbols and points that touch it. */
    internal class Place(
        val marker: Marker,
        val markers: List<Marker>,
        val points: IntArray,
    )

    val points: List<Int> = scene.data.pointsMissingFrom(pictures)
    val lines: List<Int> = if (layers.lines) scene.data.linesMissingFrom(pictures, points) else emptyList()
    val gateways: List<Place> =
        scene.data.run {
            // As in the picture; one that came later stands alone until the next picture, which comes at once
            val inPicture = pictures.firstOrNull()?.markers
            val changed = gatewaysChangedSince(pictures, this@News.lines).map { it to inPicture?.of(it) }
            val later = changed.filter { it.second == null }.map { (i, _) -> gateways.marker(i) }
            val all = inPicture?.all.orEmpty() + later
            (changed.mapNotNull { it.second }.distinct() + later).map { marker ->
                val near = reach * (1 + marker.reach() / LEAST_REACH)
                val wide = reach * (1 + GROUP_REACH / LEAST_REACH)
                Place(
                    marker,
                    all.filter { abs(it.x - marker.x) < wide + near && abs(it.y - marker.y) < wide + near },
                    points.x.near(marker.x, points.y, marker.y, points.count, near),
                )
            }
        }

    private fun Gateways.marker(i: Int) = Marker(listOf(i), x[i], y[i])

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
        reach: Double,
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
    check(version >= 0 && slideFrames >= 0)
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
    val at = place.marker.on(camera)
    val size = 2 * ceil(place.marker.half(symbols, camera)).toInt()
    val left = floor(at.x - size / 2f).toInt()
    val top = floor(at.y - size / 2f).toInt()
    val isOnMap = left > -size && left < this.size.width && top > -size && top < this.size.height
    if (!isOnMap) return

    // A small map of this place only, with room around it for symbols that reach into it
    val room = max(symbols.gateways.first().width, symbols.points.first().width)
    val side = size + 2 * room
    val x = left + size / 2.0
    val y = top + size / 2.0
    val here = Viewport(side, side, camera.viewport.density)
    val small = camera.copy(x = camera.worldX(x, y), y = camera.worldY(x, y), viewport = here)
    val counts = symbols.texts?.counts(place.markers).orEmpty()
    withTransform({
        clipRect(left.toFloat(), top.toFloat(), (left + size).toFloat(), (top + size).toFloat())
        translate((left - room).toFloat(), (top - room).toFloat())
    }) {
        drawIntoCanvas {
            val target = drawTarget(it)
            val gateways = scene.data.gateways
            MarkerPainter(symbols, Captions(counts = counts)).drawSymbols(gateways, place.markers, small, target)
            if (state.layers.points) painter.drawPoints(scene, small, target, place.points)
        }
    }
}

/** From the middle to each edge of what is drawn again, in pixels. */
private fun Marker.half(
    symbols: Symbols,
    camera: Camera,
): Float = if (isGroup) GROUP_REACH * camera.viewport.density else symbols.gateways.first().width / 2f

/** How far its symbol reaches beyond one that lies on its place, in dp. */
private fun Marker.reach(): Float = beside.getDistance() + if (isGroup) GROUP_REACH else 0f

private fun Camera.place(
    points: Points,
    point: Int,
    size: Int,
): Offset {
    val x = screenX(points.x[point], points.y[point]).toFloat()
    val y = screenY(points.x[point], points.y[point]).toFloat()
    return Offset(x - size / 2f, y - size / 2f)
}
