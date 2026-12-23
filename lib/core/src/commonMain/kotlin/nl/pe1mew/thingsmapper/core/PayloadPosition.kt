// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

/**
 * Finds the position that a node with GPS sends, in the payload its network server decoded (FDS §3.2.3).
 *
 * The names and the two marks of a failed fix are those of TTN Mapper's server (`ttnmapper-services`
 * `27fd73d`, `payload_fields_parser.go`); `gpsLocation` is that of ChirpStack (`fbdd5bf`,
 * `cayenne_lpp.rs`).
 */
public object PayloadPosition {
    private val latitude = listOf("lat", "latitude", "latitudedeg", "gps_lat")
    private val longitude = listOf("lon", "lng", "long", "longitude", "longitudedeg", "gps_lng")
    private val altitude = listOf("alt", "altitude", "height", "gpsalt", "gps_alt")
    private val accuracy = listOf("acc", "accuracy", "hacc")
    private val hdop = listOf("hdop", "gps_hdop")
    private val satellites = listOf("sats", "satellites", "numsat", "numsats")

    private val nested = listOf("location", "gps", "value")
    private val ttsCayenne = Regex("gps_(\\d+)")
    private const val CHIRPSTACK_CAYENNE = "gpslocation"

    /** Where trackers of Dragino and others say they are without a fix (doc 09 §6 rules 9 and 11). */
    private val fallbackPoints = setOf(24.35 to 24.35, -39.096433 to -27.514306)

    public fun find(decodedPayload: JsonElement?): NodePosition {
        val top = Members.of(decodedPayload)
        val place = top?.let(::places)?.firstOrNull { it.has(latitude) && it.has(longitude) }
        return when {
            decodedPayload == null || decodedPayload is JsonNull -> NodePosition.Missing(NoPositionReason.NOT_DECODED)
            place == null -> NodePosition.Missing(NoPositionReason.NO_FIELDS)
            top.saysNoFix() || place.saysNoFix() -> NodePosition.Missing(NoPositionReason.NO_FIX)
            else -> read(place, top) ?: NodePosition.Missing(NoPositionReason.NO_FIX)
        }
    }

    private fun read(
        place: Members,
        top: Members,
    ): NodePosition.Found? {
        val lat = place.number(latitude)
        val lon = place.number(longitude)
        if (lat == null || lon == null || !isFix(lat, lon)) return null
        return NodePosition.Found(
            lat = lat,
            lon = lon,
            alt = place.number(altitude) ?: top.number(altitude),
            accuracyM = place.number(accuracy) ?: top.number(accuracy),
            hdop = place.number(hdop) ?: top.number(hdop),
            satellites = (place.number(satellites) ?: top.number(satellites))?.roundToInt(),
        )
    }

    private fun places(top: Members): Sequence<Members> =
        sequence {
            yield(top)
            yieldAll(nested.mapNotNull(top::child))
            yieldAll(top.byChannel { ttsCayenne.matchEntire(it)?.groupValues?.get(1) })
            top.child(CHIRPSTACK_CAYENNE)?.let { yieldAll(it.byChannel { name -> name }) }
        }

    private fun isFix(
        lat: Double,
        lon: Double,
    ) = GatewayLocation(lat, lon).isValid && (lat to lon) !in fallbackPoints

    /** An object whose names are compared without regard to case. */
    private class Members(
        private val values: Map<String, JsonElement>,
    ) {
        fun has(names: List<String>) = names.any { it in values }

        fun number(names: List<String>): Double? =
            names.firstNotNullOfOrNull { name ->
                (values[name] as? JsonPrimitive)
                    ?.content
                    ?.trim()
                    ?.toDoubleOrNull()
                    ?.takeIf(Double::isFinite)
            }

        fun child(name: String): Members? = of(values[name])

        /** The objects whose name holds a channel number, the lowest first. */
        fun byChannel(channelOf: (String) -> String?): List<Members> =
            values.entries
                .mapNotNull { (name, value) -> channelOf(name)?.toIntOrNull()?.let { it to of(value) } }
                .sortedBy { it.first }
                .mapNotNull { it.second }

        fun saysNoFix() = says("fixfailed", "true") || says("gnss_fix", "false")

        private fun says(
            name: String,
            text: String,
        ) = (values[name] as? JsonPrimitive)?.content.equals(text, ignoreCase = true)

        companion object {
            fun of(element: JsonElement?): Members? =
                (element as? JsonObject)?.let { json ->
                    Members(json.entries.associate { it.key.lowercase() to it.value })
                }
        }
    }
}
