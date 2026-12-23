// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

/** From this zoom gateways at the same place are spread: 13 dp are 40 m there, and more on a map further away. */
private const val SPREAD_ZOOM = 15.0

// All in dp

/** Symbols closer together than this touch each other. */
private const val TOUCH = 16.0
private const val HALF_SYMBOL = 8.0

/** Room for the count of a group. */
private const val GROUP_ROOM = 26.0

/** As drawn in design/gui/map-symbols.svg; wider for many gateways. */
private const val LEAST_RADIUS = 13.3
private const val BETWEEN = 17.0

/** A symbol on the map: of one gateway, or of several at almost the same place (REQ-F-168). */
internal class Marker(
    /** Their numbers in the scene. */
    val gateways: List<Int>,
    /** In world coordinates. */
    val x: Double,
    val y: Double,
    /** How far from there the symbol is drawn, in dp; it is spread then, and a hairline leads to its place. */
    val beside: Offset = Offset.Zero,
) {
    val isGroup get() = gateways.size > 1
    val isSpread get() = beside != Offset.Zero

    fun on(camera: Camera): Offset {
        val place = Offset(camera.screenX(x, y).toFloat(), camera.screenY(x, y).toFloat())
        return place + beside * camera.viewport.density
    }

    /** The level class of the best latest reception among its gateways, or [EARLIER]. */
    fun level(gateways: Gateways): Byte =
        this.gateways
            .map { gateways.level[it] }
            .filter { it != EARLIER }
            .minOrNull() ?: EARLIER
}

/**
 * Which symbols the [gateways] have at this [zoom] (FDS-8.1). It depends on nothing else, so a map that moves or
 * turns keeps its symbols, and a new gateway changes only what lies around it.
 */
internal class Markers(
    private val gateways: Gateways,
    val zoom: Double,
) {
    private class Cluster(
        val members: MutableList<Int>,
        var x: Double,
        var y: Double,
    ) {
        val isGroup get() = members.size > 1
        val radius = { max(LEAST_RADIUS, BETWEEN / (2 * sin(PI / members.size))) }

        /** How far it reaches when it is spread. */
        val reach get() = if (isGroup) radius() + HALF_SYMBOL else HALF_SYMBOL
    }

    private val dpPerWorld = TILE_SIZE * 2.0.pow(zoom)
    private val count = gateways.count

    val all: List<Marker>
    private val markerOf = IntArray(count)

    init {
        val clusters = touching()
        val spread = if (zoom < SPREAD_ZOOM) emptySet() else clusters.filterTo(mutableSetOf()) { it.fits(clusters) }
        all = spread.flatMap { it.spread() } + (clusters - spread).withRoom().map { Marker(it.members, it.x, it.y) }
        all.forEachIndexed { i, marker -> marker.gateways.forEach { markerOf[it] = i } }
    }

    /** Null for a gateway that came later. */
    fun of(gateway: Int): Marker? = if (gateway < count) all[markerOf[gateway]] else null

    fun isFor(
        gateways: Gateways,
        zoom: Double,
    ) = count == gateways.count && this.zoom == zoom

    /** Each gateway joins the nearest one before it that it touches, so the first ones never touch each other. */
    private fun touching(): List<Cluster> {
        val clusters = mutableListOf<Cluster>()
        for (i in 0..<count) {
            val x = gateways.x[i]
            val y = gateways.y[i]
            val nearest = clusters.minByOrNull { it.distance(x, y) }
            if (nearest != null && nearest.distance(x, y) < TOUCH) {
                nearest.members += i
            } else {
                clusters += Cluster(mutableListOf(i), x, y)
            }
        }
        return clusters
    }

    private fun Cluster.distance(
        x: Double,
        y: Double,
    ): Double = hypot(nearest(x - this.x), y - this.y) * dpPerWorld

    /** Whether its gateways can be spread without touching others; on the largest map they always are. */
    private fun Cluster.fits(all: List<Cluster>): Boolean =
        isGroup &&
            (zoom >= Camera.MAX_ZOOM || all.none { it !== this && it.distance(x, y) < reach + it.reach + TOUCH / 2 })

    /** On a circle, the first one at the top, in the order in which they lie around the middle. */
    private fun Cluster.spread(): List<Marker> {
        val middleX = x + members.sumOf { nearest(gateways.x[it] - x) } / members.size
        val middleY = members.sumOf { gateways.y[it] } / members.size
        val around =
            members.sortedBy {
                val dx = nearest(gateways.x[it] - middleX) * dpPerWorld
                val dy = (gateways.y[it] - middleY) * dpPerWorld
                // Clockwise from the top; those in the middle keep their order
                if (hypot(dx, dy) < 1) 0.0 else atan2(dx, -dy).mod(2 * PI)
            }
        return around.mapIndexed { i, gateway ->
            val angle = 2 * PI * i / members.size
            val beside = Offset((radius() * sin(angle)).toFloat(), (-radius() * cos(angle)).toFloat())
            Marker(listOf(gateway), middleX, middleY, beside)
        }
    }

    /** A group also takes what its count would cover. */
    private fun List<Cluster>.withRoom(): List<Cluster> {
        val left = toMutableList()
        for (group in filter { it.isGroup }) {
            if (group !in left) continue
            val near = left.filter { it !== group && it.distance(group.x, group.y) < GROUP_ROOM }
            near.forEach { group.members += it.members }
            left -= near.toSet()
        }
        return left
    }
}

/** By the shorter way around the world. */
private fun nearest(dx: Double) = dx - round(dx)

/** The symbol whose tap target of 48 dp has this place on the screen. */
internal fun MapState.markerAt(place: Offset): Marker? {
    val reach = TAP_TARGET / 2 * camera.viewport.density
    return markers()
        .all
        .takeIf { layers.gateways }
        ?.minByOrNull { (it.on(camera) - place).getDistance() }
        ?.takeIf { (it.on(camera) - place).getDistance() <= reach }
}

private const val TAP_TARGET = 48f

/** The map on which the gateways of a group do not share one symbol any more, with the group in the middle. */
internal fun MapState.cameraFor(group: Marker): Camera {
    val gateways = scene.current().data.gateways
    var zoom = camera.zoom
    do {
        zoom = (zoom + ZOOM_STEP).coerceAtMost(Camera.MAX_ZOOM)
        val next = Markers(gateways, zoom)
        val isTogether = group.gateways.all { next.of(it) === next.of(group.gateways.first()) }
    } while (isTogether && zoom < Camera.MAX_ZOOM)
    val x = group.x + group.gateways.sumOf { nearest(gateways.x[it] - group.x) } / group.gateways.size
    val y = group.gateways.sumOf { gateways.y[it] } / group.gateways.size
    return camera.copy(x = x.mod(1.0), y = y, zoom = zoom)
}

private const val ZOOM_STEP = 0.5
