// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.isApproximate
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min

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

/** In m/s: below it the direction of a position is as good as random. */
private const val LEAST_SPEED = 1.0

/** In degrees: every turn needs another picture, and the direction of a position trembles on a straight road too. */
private const val LEAST_TURN = 10.0
private const val FULL_CIRCLE = 360.0

/** The share of the map for the circle of an approximate position. */
private const val ROOM = 0.8

/** Keeps the map at the own position or the newest point, until the user drags it away (FDS-8.4). */
public class Following internal constructor(
    private val map: MapState,
    isNew: Boolean,
) {
    /** Whether the map still waits for its first place: nobody has moved it, and nothing was there to follow. */
    internal var isNew = isNew
        private set

    public var isOn: Boolean by mutableStateOf(true)
        private set

    public var mode: FollowMode = FollowMode.POSITION
        set(value) {
            field = value
            if (value != FollowMode.POSITION) northUp()
            step()
        }

    /**
     * Whether the direction of travel points up while the map follows the own position (REQ-F-200). Without it north
     * is up.
     */
    public var turns: Boolean = false
        set(value) {
            field = value
            if (value && mode == FollowMode.POSITION) step(always = true) else northUp()
        }

    /** Set while an approximate position needs more room than the map had. */
    private var wide: Wide? = null

    /** Whether the map waits for a better place than it shows. */
    internal val isWide: Boolean get() = wide != null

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

    /** Goes on as [other] did, for the map of another session. */
    internal fun like(other: Following) {
        isOn = other.isOn
        turns = other.turns
        mode = other.mode
        wide = other.wide
    }

    private fun northUp() {
        map.camera = map.camera.copy(rotationDeg = 0.0)
    }

    /** The rotation with the direction of travel up; the same as before when that is not known or hardly another. */
    private fun rotation(always: Boolean): Double {
        val old = map.camera.rotationDeg
        // A source that tells the direction without a speed is believed
        val moving = map.position?.takeIf { (it.speed ?: LEAST_SPEED) >= LEAST_SPEED }
        val bearing = moving?.bearing?.takeIf { turns && mode == FollowMode.POSITION } ?: return old
        val new = (0.0 - bearing).mod(FULL_CIRCLE)
        return if (always || angle(old, new) >= LEAST_TURN) new else old
    }

    /** Wide enough for the circle of a [rough] position, and as before when an exact one comes. */
    private fun zoom(
        from: Camera,
        rough: Fix?,
    ): Double {
        val old = wide
        // Unless the user has chosen another one since then
        val isKept = old == null || old.zoom == from.zoom
        val before =
            when {
                !isKept -> from.zoom
                old != null -> old.before
                isNew -> STREET_LEVEL
                else -> from.zoom
            }
        if (rough == null) wide = null
        if (rough == null || !isKept) return before
        return min(before, from.zoomFor(rough, map.margins)).also { wide = Wide(it, before) }
    }

    /** After a new position or point. */
    internal fun step(always: Boolean = false) {
        val to = goal?.takeIf { isOn } ?: return
        val from = map.camera
        val stays = mode == FollowMode.NEWEST_POINT_OUTSIDE && !always && !isNew && from.shows(to, map.margins)
        val rough = map.position?.takeIf { mode == FollowMode.POSITION && it.isApproximate }
        val zoom = zoom(from, rough)
        val centred = from.copy(x = to.x, y = to.y, zoom = zoom, rotationDeg = rotation(always))
        val aside = map.margins.aside
        val next = if (aside == Offset.Zero) centred else centred.panned(aside.x.toDouble(), aside.y.toDouble())
        isNew = isNew && rough != null
        if (stays || next == from) return
        if (from !== step) before = from
        step = next
        map.camera = next
    }
}

private class Wide(
    val zoom: Double,
    val before: Double,
)

/** At this zoom the circle of the [fix] lies on the part of the map that is not covered. */
private fun Camera.zoomFor(
    fix: Fix,
    margins: Margins,
): Double {
    val room = min(viewport.width - margins.left - margins.right, viewport.height - margins.top - margins.bottom)
    val levels = log2(max(room, 1) * ROOM / (2 * fix.radius(this)))
    return (zoom + levels).coerceIn(Camera.MIN_ZOOM, STREET_LEVEL)
}

/** A place in world coordinates. */
private class Offset64(
    val x: Double,
    val y: Double,
)

/** Between two directions, the shorter way around. */
private fun angle(
    one: Double,
    other: Double,
): Double = (one - other).mod(FULL_CIRCLE).let { min(it, FULL_CIRCLE - it) }

private fun Camera.shows(
    place: Offset64,
    margins: Margins,
): Boolean {
    val edge = EDGE * viewport.density
    val at = Offset(screenX(place.x, place.y).toFloat(), screenY(place.x, place.y).toFloat())
    return at.x in margins.left + edge..viewport.width - margins.right - edge &&
        at.y in margins.top + edge..viewport.height - margins.bottom - edge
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
    val around = if (following.isBusy) camera.centre() + margins.aside else at
    camera = camera.zoomed(zoom, around.x.toDouble(), around.y.toDouble())
}
