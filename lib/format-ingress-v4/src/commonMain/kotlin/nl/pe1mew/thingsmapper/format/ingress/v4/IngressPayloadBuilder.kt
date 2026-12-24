// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.Session
import kotlin.io.encoding.Base64
import kotlin.math.roundToLong

private val UINT8 = 0L..0xFF
private val UINT32 = 0L..0xFFFF_FFFF
private val INT32 = Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()

/** Builds the body of `POST /android/v4` (doc 09 §4 and §5). */
public object IngressPayloadBuilder {
    /** With the installation id of the recording, on which the permission of TTN Mapper depends (REQ-C-012). */
    public fun build(
        measurement: Measurement,
        session: Session,
    ): JsonObject {
        val installation = mapOf("userid" to session.installationId.value, "useragent" to session.userAgent)
        return JsonObject(values(measurement) + installation.mapValues { JsonPrimitive(it.value) })
    }

    /** All that depends on the measurement alone, which is all that the server judges. */
    public fun values(measurement: Measurement): JsonObject =
        jsonOf {
            measurement.run {
                text("network_id", networkId)
                text("app_id", device.appId)
                text("dev_id", device.devId)
                text("dev_eui", device.devEui?.value)
                integer("time", time.value, Long.MIN_VALUE..Long.MAX_VALUE)
                integer("port", fPort?.toLong(), UINT8)
                integer("counter", fCnt)
                integer("frequency", radio.frequency?.value)
                text("modulation", radio.modulation?.name)
                integer("bandwidth", radio.bandwidth?.value)
                integer("spreading_factor", radio.spreadingFactor?.toLong(), UINT8)
                integer("bit_rate", radio.bitRate)
                text("coding_rate", radio.codingRate)
                element("gateways", JsonArray(receptions.map(::gateway)))
                number("latitude", position?.lat)
                number("longitude", position?.lon)
                number("altitude", position?.alt)
                number("accuracy_meters", position?.accuracyM)
                integer("satellites", position?.satellites?.toLong())
                number("hdop", position?.hdop)
                text("accuracy_source", position?.source?.label)
                text("experiment", experiment)
            }
        }

    private fun gateway(reception: Reception) =
        jsonOf {
            reception.run {
                text("network_id", networkId)
                text("gtw_id", gatewayId)
                text("gtw_eui", gatewayEui?.value)
                integer("antenna_index", antennaIndex?.toLong(), UINT8)
                integer("time", time?.value, Long.MIN_VALUE..Long.MAX_VALUE)
                integer("timestamp", timestamp, UINT32)
                integer("fine_timestamp", fineTimestamp)
                text("fine_timestamp_encrypted", encryptedFineTimestamp?.takeIf(::isBase64))
                text("encrypted_fine_timestamp_key_id", encryptedFineTimestampKeyId)
                integer("channel", channelIndex?.toLong(), UINT32)
                number("rssi", rssi?.value)
                number("signal_rssi", signalRssi?.value)
                number("snr", snr?.value)
                number("latitude", location?.lat)
                number("longitude", location?.lon)
                integer("altitude", location?.alt.rounded(), INT32)
                integer("location_accuracy", location?.accuracyM.rounded(), INT32)
                text("location_source", location?.source)
                text("description", description)
            }
        }

    private fun Double?.rounded() = this?.takeIf { it.isFinite() }?.roundToLong()

    private fun isBase64(text: String) = runCatching { Base64.decode(text) }.isSuccess
}
