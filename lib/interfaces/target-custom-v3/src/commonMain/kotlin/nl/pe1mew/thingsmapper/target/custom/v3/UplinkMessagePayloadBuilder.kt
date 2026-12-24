// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v3

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.Position
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.Rfc3339
import nl.pe1mew.thingsmapper.format.ingress.v4.JsonMembers
import nl.pe1mew.thingsmapper.format.ingress.v4.jsonOf
import kotlin.math.roundToLong

/** The start of the network ids of The Things Stack: `NS_TTS_V3://{tenant}@{net id}` (FDS §3.3). */
internal const val NETWORKS = "NS_TTS_V3://"

private const val BELOW_SEA = Int.MIN_VALUE.toLong()

/**
 * Builds an uplink message in the structure of The Things Stack, with the position as its decoded payload
 * (FDS-10.6). It carries what a coverage map needs and nothing else (REQ-NF-007).
 */
internal object UplinkMessagePayloadBuilder {
    fun build(measurement: Measurement): JsonObject =
        jsonOf {
            child("end_device_ids") {
                text("device_id", measurement.device.devId)
                child("application_ids") { text("application_id", measurement.device.appId) }
                text("dev_eui", measurement.device.devEui?.value)
            }
            text("received_at", Rfc3339.format(measurement.time))
            child("uplink_message") { uplink(measurement) }
        }

    private fun JsonMembers.uplink(measurement: Measurement) {
        integer("f_port", measurement.fPort?.toLong())
        integer("f_cnt", measurement.fCnt)
        child("decoded_payload") { measurement.position?.let { position(it) } }
        element("rx_metadata", JsonArray(measurement.receptions.map { jsonOf { reception(it) } }))
        child("settings") {
            child("data_rate") { dataRate(measurement.radio) }
            // 64 bits: as a string
            text(
                "frequency",
                measurement.radio.frequency
                    ?.value
                    ?.toString(),
            )
        }
        text("received_at", measurement.receptionTime?.let(Rfc3339::format))
        child("network_ids") {
            val network = measurement.networkId?.takeIf { it.startsWith(NETWORKS) }?.removePrefix(NETWORKS)
            text("net_id", network?.substringAfterLast('@'))
            text("tenant_id", network?.substringBeforeLast('@'))
        }
    }

    /** Always under these names, also when the node itself sends its position under others. */
    private fun JsonMembers.position(position: Position) {
        number("latitude", position.lat)
        number("longitude", position.lon)
        number("altitude", position.alt)
        number("hdop", position.hdop)
        integer("sats", position.satellites?.toLong())
        number("accuracy", position.accuracyM)
    }

    private fun JsonMembers.dataRate(radio: RadioParams) {
        when (radio.modulation) {
            Modulation.LORA -> {
                child("lora") {
                    integer("bandwidth", radio.bandwidth?.value)
                    integer("spreading_factor", radio.spreadingFactor?.toLong())
                    text("coding_rate", radio.codingRate)
                }
            }

            Modulation.FSK -> {
                child("fsk") { integer("bit_rate", radio.bitRate) }
            }

            Modulation.LR_FHSS, null -> {}
        }
    }

    private fun JsonMembers.reception(reception: Reception) {
        child("gateway_ids") {
            text("gateway_id", reception.gatewayId)
            text("eui", reception.gatewayEui?.value)
        }
        text("time", reception.time?.let(Rfc3339::format))
        integer("timestamp", reception.timestamp)
        number("rssi", reception.rssi?.value)
        number("channel_rssi", reception.rssi?.value)
        number("signal_rssi", reception.signalRssi?.value)
        number("snr", reception.snr?.value)
        integer("channel_index", reception.channelIndex?.toLong())
        child("location") {
            number("latitude", reception.location?.lat)
            number("longitude", reception.location?.lon)
            // A whole number in The Things Stack
            integer("altitude", reception.location?.alt?.roundToLong(), BELOW_SEA..Int.MAX_VALUE)
            text("source", reception.location?.source)
        }
    }
}
