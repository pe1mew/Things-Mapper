// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlin.math.abs
import kotlin.math.roundToLong

/** Such as "52.00000, 5.00000": in this form other programs can read it. */
internal fun coordinates(
    lat: Double,
    lon: Double,
): Phrase = Phrase.Verbatim("${degrees(lat)}, ${degrees(lon)}")

/** With a point in every language, about a metre exact. */
internal fun degrees(value: Double): String {
    val parts = (abs(value) * DEGREE_PARTS).roundToLong()
    val sign = if (value < 0 && parts > 0) "-" else ""
    return "$sign${parts / DEGREE_PARTS}.${"${parts % DEGREE_PARTS}".padStart(DEGREE_DECIMALS, '0')}"
}

private const val DEGREE_DECIMALS = 5
private const val DEGREE_PARTS = 100_000L
