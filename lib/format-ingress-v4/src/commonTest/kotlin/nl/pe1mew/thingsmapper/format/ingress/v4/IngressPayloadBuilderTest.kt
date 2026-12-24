// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals

class IngressPayloadBuilderTest {
    private fun JsonObject.text(name: String) = (get(name) as? JsonPrimitive)?.content

    private fun gateway(reception: Reception): JsonObject {
        val payload = IngressPayloadBuilder.values(exampleMeasurement(receptions = listOf(reception)))
        return payload
            .getValue("gateways")
            .jsonArray
            .single()
            .jsonObject
    }

    private val bare: Measurement =
        exampleMeasurement(position = null, receptions = emptyList()).copy(
            networkId = null,
            device = DeviceIds(null, null, null),
            fPort = null,
            fCnt = null,
            radio = RadioParams(null, null, null, null, null, null),
            experiment = null,
        )

    @Test
    fun hasEveryMember() {
        val payload = IngressPayloadBuilder.build(exampleMeasurement(), exampleSession())
        val names =
            "network_id app_id dev_id dev_eui time port counter frequency modulation bandwidth spreading_factor " +
                "bit_rate coding_rate gateways latitude longitude altitude accuracy_meters satellites hdop " +
                "accuracy_source experiment userid useragent"
        assertEquals(names.split(" "), payload.keys.toList())
        val ofGateway =
            "network_id gtw_id gtw_eui antenna_index time timestamp fine_timestamp fine_timestamp_encrypted " +
                "encrypted_fine_timestamp_key_id channel rssi signal_rssi snr latitude longitude altitude " +
                "location_accuracy location_source description"
        assertEquals(ofGateway.split(" "), gateway(exampleReception("eui-b827ebfffe123456")).keys.toList())
        assertEquals("gps", payload.text("accuracy_source"))
        assertEquals("experiment", payload.text("experiment"))
    }

    /** TC-UP-19. */
    @Test
    fun whatIsNotKnownIsLeftOut() {
        val payload = IngressPayloadBuilder.build(bare, exampleSession())
        assertEquals(setOf("time", "gateways", "userid", "useragent"), payload.keys)
        assertEquals(setOf("gtw_id"), gateway(Reception(gatewayId = "a")).keys)
    }

    /** REQ-C-012: of the installation that recorded it, also after an import elsewhere. */
    @Test
    fun theInstallationIsThatOfTheRecording() {
        val session = exampleSession().copy(installationId = InstallationId("other"), userAgent = "Other/1")
        val payload = IngressPayloadBuilder.build(bare, session)
        assertEquals("other" to "Other/1", payload.text("userid") to payload.text("useragent"))
    }

    @Test
    fun wholeNumbersAreRounded() {
        val at = GatewayLocation(52.1, 5.2, alt = -3.6, accuracyM = 12.5)
        val gateway = gateway(exampleReception().copy(location = at))
        assertEquals("-4" to "13", gateway.text("altitude") to gateway.text("location_accuracy"))
    }

    /** The server would refuse all of the measurement for one of these. */
    @Test
    fun whatTheServerCannotReadIsLeftOut() {
        val odd =
            exampleReception().copy(
                antennaIndex = 256,
                timestamp = 4_294_967_296,
                fineTimestamp = -1,
                encryptedFineTimestamp = "no base64!",
                channelIndex = -1,
                rssi = Dbm(Double.NaN),
                location = GatewayLocation(52.1, 5.2, alt = 1e12, accuracyM = Double.POSITIVE_INFINITY, source = "GPS"),
            )
        val left = setOf("antenna_index", "timestamp", "fine_timestamp", "fine_timestamp_encrypted", "channel", "rssi")
        val gone = gateway(exampleReception()).keys - gateway(odd).keys
        assertEquals(left + setOf("altitude", "location_accuracy"), gone)
        val measurement = exampleMeasurement(position = examplePosition().copy(alt = Double.NaN)).copy(fPort = 256)
        val payload = IngressPayloadBuilder.values(measurement)
        assertEquals(setOf("altitude", "port"), IngressPayloadBuilder.values(exampleMeasurement()).keys - payload.keys)
        assertEquals(emptyList(), payload.values.filter { it is JsonNull })
    }
}
