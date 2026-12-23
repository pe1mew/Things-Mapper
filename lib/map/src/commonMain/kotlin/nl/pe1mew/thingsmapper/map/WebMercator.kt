// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

private const val HALF_CIRCLE = 180.0
private const val FULL_CIRCLE = 360.0

/** The latitude at which the square map of the world ends. */
private const val MAX_LAT = 85.0511287798066

/**
 * Places on the map as fractions of the square world map (TDS-7.1): x from 0 at 180° W to 1 at 180° E,
 * y from 0 in the north to 1 in the south. Layers keep these, so a frame needs no trigonometry.
 */
public object WebMercator {
    public fun x(lon: Double): Double = (lon + HALF_CIRCLE) / FULL_CIRCLE

    public fun y(lat: Double): Double {
        val s = sin(lat.coerceIn(-MAX_LAT, MAX_LAT) * PI / HALF_CIRCLE)
        return (1 - ln((1 + s) / (1 - s)) / (2 * PI)) / 2
    }

    public fun lon(x: Double): Double = x * FULL_CIRCLE - HALF_CIRCLE

    public fun lat(y: Double): Double = (2 * atan(exp(PI * (1 - 2 * y))) - PI / 2) * HALF_CIRCLE / PI
}
