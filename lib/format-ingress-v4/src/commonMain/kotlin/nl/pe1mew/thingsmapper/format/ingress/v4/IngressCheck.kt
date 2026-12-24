// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.WithheldReason

/**
 * The upload check (FDS-10.5): the rules by which the ingress API refuses a measurement, in its order and
 * with its limits, from the version pinned in doc 09 §11. They change only together with that pin.
 */
public object IngressCheck {
    private const val LEAST_SATELLITES = 4
    private const val POOREST_ACCURACY = 15
    private const val HIGHEST_HDOP = 5
    private const val LATITUDE_END = 89.0
    private const val LONGITUDE_END = 180.0
    private const val NULL_ISLAND = 1.0

    /** Where a node says it is while it does not know. */
    private const val DRAGINO = 24.35
    private const val ATLANTIC_LAT = -39.096433
    private const val ATLANTIC_LON = -27.514306

    private class Rule(
        val reason: WithheldReason,
        val members: List<String>,
        val breaks: (Place) -> Boolean,
    )

    private class Place(
        payload: JsonObject,
    ) {
        val satellites = payload.number("satellites")
        val accuracy = payload.number("accuracy_meters")
        val hdop = payload.number("hdop")
        val lat = payload.number("latitude")
        val lon = payload.number("longitude")
    }

    /** By their number in doc 09 §6, from 1. */
    private val rules =
        listOf(
            // For the server an absent value is 0, and 0 counts as not set
            Rule(WithheldReason.SATELLITES, listOf("satellites")) {
                it.satellites != 0.0 &&
                    it.satellites < LEAST_SATELLITES
            },
            Rule(WithheldReason.ACCURACY, listOf("accuracy_meters")) {
                it.accuracy != 0.0 &&
                    it.accuracy > POOREST_ACCURACY
            },
            Rule(WithheldReason.HDOP, listOf("hdop")) { it.hdop != 0.0 && it.hdop > HIGHEST_HDOP },
            position { it.lat == 0.0 },
            position { it.lat >= LATITUDE_END || it.lat <= -LATITUDE_END },
            position { it.lon == 0.0 },
            position { it.lon >= LONGITUDE_END || it.lon <= -LONGITUDE_END },
            position { it.lat.isNearZero() && it.lon.isNearZero() },
            position { it.lat == DRAGINO && it.lon == DRAGINO },
            position { it.lat == it.lon },
            position { it.lat == ATLANTIC_LAT && it.lon == ATLANTIC_LON },
        )

    /** Judges a [payload] of [IngressPayloadBuilder], so exactly the values that would be sent. */
    public fun evaluate(payload: JsonObject): CheckResult {
        val place = Place(payload)
        // The server does not judge an experiment, and keeps it apart
        val broken = if ("experiment" in payload) -1 else rules.indexOfFirst { it.breaks(place) }
        val rule = rules.getOrNull(broken) ?: return CheckResult.Pass
        val value = rule.members.joinToString(", ") { (payload[it] as? JsonPrimitive)?.content ?: "0" }
        return CheckResult.Withheld(broken + 1, rule.reason, value)
    }

    private fun position(breaks: (Place) -> Boolean) =
        Rule(WithheldReason.POSITION, listOf("latitude", "longitude"), breaks)

    private fun JsonObject.number(name: String) = (get(name) as? JsonPrimitive)?.double ?: 0.0

    private fun Double.isNearZero() = this > -NULL_ISLAND && this < NULL_ISLAND
}
