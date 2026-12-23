// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal const val MAX_LAT = 90.0
internal const val MAX_LON = 180.0
internal const val FULL_CIRCLE = 360.0
private const val EARTH_RADIUS_M = 6_371_008.8

internal const val METRES_PER_DEGREE = EARTH_RADIUS_M * PI / MAX_LON

internal fun radians(degrees: Double): Double = degrees * PI / MAX_LON

/** Brings a longitude that has crossed the 180° meridian back into its range. */
internal fun normaliseLon(lon: Double): Double =
    when {
        lon > MAX_LON -> lon - FULL_CIRCLE
        lon < -MAX_LON -> lon + FULL_CIRCLE
        else -> lon
    }

/** Great-circle distance in metres between two places in degrees (haversine). */
public fun distanceM(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
): Double {
    val a =
        sin(radians(lat2 - lat1) / 2).pow(2) +
            cos(radians(lat1)) * cos(radians(lat2)) * sin(radians(lon2 - lon1) / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(min(1.0, sqrt(a)))
}
