// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/** Positions between and after fixes (FDS-4.3). */
public object PositionAt {
    /** Between fixes further apart the path is unknown; ahead of a fix it is a guess. */
    internal val REACH: Duration = 2.seconds

    /**
     * The position at [t] on the straight line from [before] to [after], with the worse
     * quality of both, so that the upload check judges it no better than what was measured.
     */
    public fun interpolate(
        before: Fix,
        after: Fix,
        t: EpochNanos,
    ): Position {
        require(before.time <= t && t <= after.time) { "the time does not lie between the two fixes" }
        val span = (after.time - before.time).toDouble(DurationUnit.SECONDS)
        val part = if (span > 0) (t - before.time).toDouble(DurationUnit.SECONDS) / span else 0.0
        val nearer = if (t - before.time <= after.time - t) before else after
        return Position(
            fixTime = t,
            lat = between(before.lat, after.lat, part),
            // The short way round, also across the 180° meridian
            lon = normaliseLon(before.lon + normaliseLon(after.lon - before.lon) * part),
            source = nearer.source,
            method = PositionMethod.INTERPOLATED,
            alt = merge(before.alt, after.alt) { a, b -> between(a, b, part) },
            accuracyM = merge(before.accuracyM, after.accuracyM, ::maxOf),
            hdop = merge(before.hdop, after.hdop, ::maxOf),
            satellites = merge(before.satellites, after.satellites, ::minOf),
            speed = nearer.speed,
            bearing = nearer.bearing,
        )
    }

    /** The position at [t], at most 2 s ahead of [fix]; without speed and bearing the fix itself. */
    public fun project(
        fix: Fix,
        t: EpochNanos,
    ): Position {
        val here = fix.toPosition(PositionMethod.PROJECTED)
        val speed = fix.speed
        val bearing = fix.bearing
        if (speed == null || bearing == null) return here
        val ahead = (t - fix.time).coerceIn(Duration.ZERO, REACH)
        val degrees = speed * ahead.toDouble(DurationUnit.SECONDS) / METRES_PER_DEGREE
        // At a pole there is no east or west
        val perLon = cos(radians(fix.lat)).coerceAtLeast(POLE)
        return here.copy(
            fixTime = fix.time + ahead,
            lat = (fix.lat + degrees * cos(radians(bearing))).coerceIn(-MAX_LAT, MAX_LAT),
            lon = normaliseLon(fix.lon + degrees * sin(radians(bearing)) / perLon),
        )
    }

    private const val POLE = 1e-6

    private fun between(
        a: Double,
        b: Double,
        part: Double,
    ) = a + (b - a) * part

    /** A value that only one of the two has is taken from that one. */
    private fun <T : Any> merge(
        a: T?,
        b: T?,
        both: (T, T) -> T,
    ): T? = if (a != null && b != null) both(a, b) else a ?: b
}

internal fun Fix.toPosition(method: PositionMethod) =
    Position(time, lat, lon, source, method, alt, accuracyM, hdop, satellites, speed, bearing)
