// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/** What the map follows (FDS-8.4). */
public enum class FollowMode {
    /** The own position. */
    POSITION,

    /** The newest live point, in a session that does not use the position of the app. */
    NEWEST_POINT,

    /** The same with several nodes, which may be far apart: only when that point is not on the map. */
    NEWEST_POINT_OUTSIDE,
}

/** At this zoom the first place comes on a map that nobody has moved yet. */
private const val STREET_LEVEL = 16.0

/** A point closer to the edge than this, in dp, counts as outside. */
private const val EDGE = 24f

/** Keeps the map at the own position or the newest point, until the user drags it away (FDS-8.4). */
public class Following internal constructor(
    private val map: MapState,
    private var isNew: Boolean,
) {
    public var isOn: Boolean by mutableStateOf(true)
        private set

    public var mode: FollowMode = FollowMode.POSITION
        set(value) {
            field = value
            step()
        }

    /** The camera of the latest step, and the one from before the steps. */
    private var step: Camera? = null
    private var before = map.camera

    /** The camera, but the same one during the steps, because a map that follows rests between them. */
    internal val rest: Camera get() = map.camera.let { if (it === step) before else it }

    private val goal: Offset64?
        get() =
            if (mode == FollowMode.POSITION) {
                map.position?.let { Offset64(WebMercator.x(it.lon), WebMercator.y(it.lat)) }
            } else {
                val points =
                    map.scene
                        .current()
                        .data.points
                map.scene.newest
                    .takeIf { it >= 0 }
                    ?.let { i ->
                        // The place where a point goes, not where it is on its way
                        val slide = map.scene.slides.of(i)
                        Offset64(slide?.toX ?: points.x[i], slide?.toY ?: points.y[i])
                    }
            }

    /** Whether there is something to follow, so that zooming keeps it in the centre. */
    internal val isBusy: Boolean get() = isOn && goal != null

    /** Brings the map back, for the re-centre control. */
    public fun resume() {
        isOn = true
        step(always = true)
    }

    internal fun stop() {
        isOn = false
        isNew = false
    }

    /** After a new position or point. */
    internal fun step(always: Boolean = false) {
        val to = goal?.takeIf { isOn } ?: return
        val from = map.camera
        val stays = mode == FollowMode.NEWEST_POINT_OUTSIDE && !always && !isNew && from.shows(to)
        val next = from.copy(x = to.x, y = to.y, zoom = if (isNew) STREET_LEVEL else from.zoom)
        isNew = false
        if (stays || next == from) return
        if (from !== step) before = from
        step = next
        map.camera = next
    }
}

/** A place in world coordinates. */
private class Offset64(
    val x: Double,
    val y: Double,
)

private fun Camera.shows(place: Offset64): Boolean {
    val edge = EDGE * viewport.density
    val at = Offset(screenX(place.x, place.y).toFloat(), screenY(place.x, place.y).toFloat())
    return at.x in edge..viewport.width - edge && at.y in edge..viewport.height - edge
}

/** A drag with one finger or the mouse moves the map away from what it follows. */
internal fun MapState.dragged(by: Offset) {
    if (by == Offset.Zero) return
    following.stop()
    camera = camera.panned(by.x.toDouble(), by.y.toDouble())
}

/** Two fingers move and zoom the map; one that follows is zoomed only, or the next position would make it jump. */
internal fun MapState.pinched(
    by: Offset,
    levels: Float,
    at: Offset,
) {
    if (!following.isBusy) camera = camera.panned(by.x.toDouble(), by.y.toDouble())
    zoomBy(levels.toDouble(), at)
}

/** Around a place on the screen, or around what the map follows. */
internal fun MapState.zoomBy(
    levels: Double,
    at: Offset,
) {
    zoomTo(camera.zoom + levels, at)
}

internal fun MapState.zoomTo(
    zoom: Double,
    at: Offset,
) {
    camera = if (following.isBusy) camera.zoomed(zoom) else camera.zoomed(zoom, at.x.toDouble(), at.y.toDouble())
}
