// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.EpochNanos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration

private const val FIRST_CAPACITY = 256
private const val HALF_CIRCLE = 180.0

/** The equator in metres, which is the width of the map of the world. */
private const val EQUATOR_M = 40_075_016.7

/** No fix lies further from the line than this: hardly more than a receiver is wrong by. */
internal const val TRACK_TOLERANCE_M = 3.0

/**
 * The corners of the line along which the user travelled, in world coordinates; at a corner that [starts] a part, no
 * line comes from the one before. The arrays may be longer than [count].
 */
internal class Track(
    val x: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val y: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val starts: BooleanArray = BooleanArray(FIRST_CAPACITY),
    val count: Int = 0,
) {
    fun sized(room: Int) = Track(x.copyOf(room), y.copyOf(room), starts.copyOf(room), count)

    fun plus(
        x: Double,
        y: Double,
        starts: Boolean,
    ): Track {
        val to = if (count < this.x.size) this else sized(2 * count)
        to.x[count] = x
        to.y[count] = y
        to.starts[count] = starts
        return Track(to.x, to.y, to.starts, count + 1)
    }
}

/**
 * Makes the line out of fixes (FDS-8.7). A fix each second would be 3600 pieces an hour, most of them along one
 * straight road: the last corner moves on instead, as long as the line passes all fixes since the corner before at
 * [TRACK_TOLERANCE_M] at most.
 */
internal class TrackPen {
    private var last: EpochNanos? = null

    /** How far the last corner is from the one before, as a part of the world; 0 as long as there is only one. */
    private var reach = 0.0

    /** The direction in which the last corner was first seen, and how far a line may turn from it. */
    private var direction = 0.0
    private var turns = 0.0..0.0

    /** The [track] up to a fix at x, y; after more than [longestGap] without one a new part starts. */
    fun move(
        track: Track,
        x: Double,
        y: Double,
        time: EpochNanos,
        longestGap: Duration,
    ): Track {
        val before = last
        last = time
        // Beyond the date line the map begins anew
        val isApart =
            before == null || (time - before).absoluteValue > longestGap || abs(x - track.x[track.count - 1]) > 1.0 / 2
        if (isApart) {
            reach = 0.0
            return track.plus(x, y, starts = true)
        }
        if (reach > 0 && !continues(track, x, y)) reach = 0.0
        return if (reach > 0) track else from(track, x, y)
    }

    /** Whether the last corner can stand for this place too; moves it there when that is further on. */
    private fun continues(
        track: Track,
        x: Double,
        y: Double,
    ): Boolean {
        val end = track.count - 1
        val (dx, dy) = x - track.x[end - 1] to y - track.y[end - 1]
        val distance = hypot(dx, dy)
        val tolerance = tolerance(y)
        val turn = turn(atan2(dy, dx) - direction)
        if (turn !in turns || distance < reach - tolerance) return false
        if (distance > reach) {
            reach = distance
            track.x[end] = x
            track.y[end] = y
        }
        val most = asin(min(1.0, tolerance / distance))
        turns = max(turns.start, turn - most)..min(turns.endInclusive, turn + most)
        return true
    }

    /** The first place away from the last corner; who stands still adds nothing. */
    private fun from(
        track: Track,
        x: Double,
        y: Double,
    ): Track {
        val end = track.count - 1
        val (dx, dy) = x - track.x[end] to y - track.y[end]
        val distance = hypot(dx, dy)
        val tolerance = tolerance(y)
        if (distance <= tolerance) return track
        reach = distance
        direction = atan2(dy, dx)
        turns = asin(tolerance / distance).let { -it..it }
        return track.plus(x, y, starts = false)
    }

    /** As a part of the world, which the map stretches towards the poles. */
    private fun tolerance(y: Double) = TRACK_TOLERANCE_M / (EQUATOR_M * cos(WebMercator.lat(y) * PI / HALF_CIRCLE))

    private fun turn(angle: Double) =
        when {
            angle > PI -> angle - 2 * PI
            angle < -PI -> angle + 2 * PI
            else -> angle
        }
}
