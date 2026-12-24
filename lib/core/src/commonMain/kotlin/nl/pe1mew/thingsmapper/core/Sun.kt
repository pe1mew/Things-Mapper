// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The centre of the sun is this far below the horizon at sunset, with its radius and the bending of light. */
private const val HORIZON = -0.833

/** 2000-01-01 12:00 UTC, from which the formulas count, in seconds since 1970. */
private const val EPOCH_2000 = 946_728_000L
private const val SECONDS_PER_DAY = 86_400.0
private const val NANOS_PER_SECOND = 1_000_000_000L

/**
 * Whether the sun is below the horizon at a place in degrees (FDS-12.3), by the low-precision formulas of the
 * Astronomical Almanac: good to 0.01°, a few seconds of sunset in the Netherlands.
 */
public fun isNight(
    lat: Double,
    lon: Double,
    time: EpochNanos,
): Boolean = sunElevation(lat, lon, time) < HORIZON

/** In degrees above the horizon, without the bending of light. */
@Suppress("MagicNumber") // The numbers of the formulas
internal fun sunElevation(
    lat: Double,
    lon: Double,
    time: EpochNanos,
): Double {
    val days = (time.value / NANOS_PER_SECOND - EPOCH_2000) / SECONDS_PER_DAY
    val anomaly = radians(357.528 + 0.9856003 * days)
    val longitude = radians(280.460 + 0.9856474 * days + 1.915 * sin(anomaly) + 0.020 * sin(2 * anomaly))
    val tilt = radians(23.439 - 0.0000004 * days)
    val ascension = atan2(cos(tilt) * sin(longitude), cos(longitude))
    val declination = asin(sin(tilt) * sin(longitude))
    // How far the earth has turned since the sun stood in the south
    val hourAngle = radians(280.46062 + 360.98564737 * days + lon) - ascension
    val sine = sin(radians(lat)) * sin(declination) + cos(radians(lat)) * cos(declination) * cos(hourAngle)
    return asin(sine) * 180 / PI
}
