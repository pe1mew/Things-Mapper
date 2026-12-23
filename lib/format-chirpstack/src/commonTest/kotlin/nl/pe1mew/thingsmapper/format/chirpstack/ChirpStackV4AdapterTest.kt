// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.chirpstack

import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.Hz
import nl.pe1mew.thingsmapper.core.IgnoreReason
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.Rfc3339
import nl.pe1mew.thingsmapper.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChirpStackV4AdapterTest {
    private val application = "17c82e96-0000-4000-8000-d5e6e0a1c7b1"
    private val arrival = time("2026-12-01T10:00:01.5Z")
    private val profile =
        Profile(
            id = ProfileId("p"),
            name = "Own server",
            type = NetworkServerType.CHIRPSTACK_V4,
            host = "192.168.1.10",
            port = 1883,
            applicationId = application,
            networkName = " my-net ",
            deviceIds = listOf("70B3D57ED0000001"),
        )

    private fun time(text: String): EpochNanos = checkNotNull(Rfc3339.parse(text))

    private fun raw(
        json: String,
        topic: String? = null,
    ) = RawMessage(topic, json.encodeToByteArray(), arrival)

    private fun parse(
        name: String,
        profile: Profile = this.profile,
    ) = ChirpStackV4Adapter.parse(raw(Fixtures.chirpstack.getValue(name)), profile)

    private fun uplink(name: String): ParsedUplink {
        val parsed = assertIs<ParseResult.Parsed>(parse(name), name)
        assertEquals(emptyList(), parsed.malformed, name)
        return parsed.uplink
    }

    /** TC-IN-02. */
    @Test
    fun readsEveryField() {
        val eventTime = time("2026-12-01T10:00:00.500123456Z")
        val expected =
            ParsedUplink(
                device = DeviceIds("Coverage test", "Mapper 1", Eui.parse("70B3D57ED0000001")),
                time = eventTime,
                receptionTime = eventTime,
                radio = RadioParams(Hz(868_300_000), Modulation.LORA, Hz(125_000), 7, codingRate = "4/5"),
                receptions =
                    listOf(
                        Reception(
                            gatewayId = "eui-00000000000000a1",
                            networkId = "NS_CHIRP://my-net",
                            gatewayEui = Eui.parse("00000000000000A1"),
                            antennaIndex = 0,
                            time = time("2026-12-01T10:00:00.412345678Z"),
                            channelIndex = 3,
                            rssi = Dbm(-97.0),
                            snr = Db(7.5),
                            location = GatewayLocation(52.1, 5.2, alt = 30.0, source = "GPS"),
                        ),
                    ),
                nodePosition = NodePosition.Missing(NoPositionReason.NOT_DECODED),
                networkId = "NS_CHIRP://my-net",
                fPort = 1,
                fCnt = 42,
            )
        assertEquals(expected, uplink("lora-sf7"))
    }

    /** TC-IN-02, TC-PO-11: messages of real nodes; the event time of the first is before the reception. */
    @Test
    fun readsTheRecordedMessages() {
        val names = Fixtures.chirpstack.keys.filter { it.startsWith("recorded-") }
        assertTrue(names.size >= 2)
        names.forEach { name ->
            val uplink = uplink(name)
            val json = Fixtures.chirpstack.getValue(name)
            val received = Regex("\"nsTime\": \"([^\"]+)\"").findAll(json).map { time(it.groupValues[1]) }.toList()
            assertEquals(received.size, uplink.receptions.size, name)
            assertEquals(received.min(), uplink.receptionTime, name)
        }
    }

    /** TC-IN-02. */
    @Test
    fun readsEveryUplinkOfTheFixtures() {
        val names = Fixtures.chirpstack.keys - "status"
        assertTrue(names.size >= 10)
        names.forEach { name ->
            val uplink = uplink(name)
            assertTrue(uplink.radio.modulation != null && uplink.radio.frequency != null, name)
            assertTrue(uplink.receptions.all { it.rssi != null && it.time != null }, name)
        }
    }

    @Test
    fun readsEveryModulation() {
        assertEquals(RadioParams(Hz(868_300_000), Modulation.FSK, bitRate = 50_000), uplink("fsk").radio)
        val lrFhss = RadioParams(Hz(868_300_000), Modulation.LR_FHSS, Hz(137_000), codingRate = "2/6")
        assertEquals(lrFhss, uplink("lr-fhss").radio)
    }

    @Test
    fun readsEveryGateway() {
        val (first, second, third) = uplink("lora-sf12-three-gateways").receptions
        assertEquals(0, first.antennaIndex)
        assertEquals(1, second.antennaIndex)
        assertEquals(time("2026-12-01T10:00:00.452345678Z"), second.time)
        assertEquals(GatewayLocation(52.2, 5.3, accuracyM = 25.0, source = "CONFIG"), second.location)
        assertNull(third.location)
    }

    @Test
    fun dropsAReceptionWithAWrongChecksum() {
        assertEquals("eui-00000000000000a1", uplink("bad-crc").receptions.single().gatewayId)
        assertEquals(1, uplink("without-crc-status").receptions.size)
        assertEquals(emptyList(), uplink("without-gateway").receptions)
    }

    /** TC-PO-11. */
    @Test
    fun takesTheNextBestTime() {
        val byGateway = uplink("without-time")
        assertEquals(time("2026-12-01T10:00:00.412345678Z"), byGateway.time)
        assertEquals(byGateway.time, byGateway.receptionTime)
        val byArrival = uplink("without-any-time")
        assertEquals(arrival, byArrival.time)
        assertNull(byArrival.receptionTime)
        assertTrue(byArrival.timeEstimated)
        assertFalse(byGateway.timeEstimated)
    }

    /** TC-PO-11: without GPS time the event may have the clock of any gateway. */
    @Test
    fun theReceptionTimeIsThatOfTheNetworkServer() {
        val withoutGps = Fixtures.chirpstack.getValue("lora-sf12-three-gateways").replace("timeSinceGpsEpoch", "none")
        val uplink = assertIs<ParseResult.Parsed>(ChirpStackV4Adapter.parse(raw(withoutGps), profile)).uplink
        assertEquals(time("2026-12-01T10:00:00.452345678Z"), uplink.receptionTime)
        assertEquals(time("2026-12-01T10:00:00.500123456Z"), uplink.time)
        val old = withoutGps.replace("nsTime", "none")
        val withoutServerTime = assertIs<ParseResult.Parsed>(ChirpStackV4Adapter.parse(raw(old), profile)).uplink
        assertEquals(withoutServerTime.time, withoutServerTime.receptionTime)
    }

    /** TC-IN-05, TC-PO-15. */
    @Test
    fun readsNumbersInStringsAndThePositionOfTheNode() {
        val uplink = uplink("cayenne-position-numbers-as-strings")
        assertEquals(65_536, uplink.fCnt)
        assertEquals(Hz(868_500_000), uplink.radio.frequency)
        assertEquals("CR_LI_4_5", uplink.radio.codingRate)
        assertEquals(Dbm(-101.0), uplink.receptions.single().rssi)
        assertEquals(NodePosition.Found(52.0901, 5.1214, alt = 4.5), uplink.nodePosition)
    }

    /** TC-IN-04. */
    @Test
    fun withoutANetworkNameThereIsNoNetworkId() {
        listOf(null, " ").forEach { name ->
            val parsed = assertIs<ParseResult.Parsed>(parse("lora-sf7", profile.copy(networkName = name)))
            assertNull(parsed.uplink.networkId)
            assertNull(
                parsed.uplink.receptions
                    .single()
                    .networkId,
            )
        }
    }

    /** TC-IN-07. */
    @Test
    fun recognisesVersion3() {
        val message = raw(Fixtures.upstreamFixtures.getValue("chirpstack-v3"))
        val error = assertIs<ParseResult.Error>(ChirpStackV4Adapter.parse(message, profile))
        assertEquals(ParseError.CHIRPSTACK_V3, error.reason)
    }

    /** TC-IN-06. */
    @Test
    fun anythingElseIsNoUplink() {
        assertEquals(ParseResult.Ignored(IgnoreReason.NO_UPLINK), parse("status"))

        fun reason(json: String) = assertIs<ParseResult.Error>(ChirpStackV4Adapter.parse(raw(json), profile)).reason
        assertEquals(ParseError.NOT_JSON, reason(""))
        assertEquals(ParseError.NO_DEVICE, reason(Fixtures.tts.getValue("lora-sf8")))
    }

    /** TC-PR-03. */
    @Test
    fun derivesTopics() {
        val device = "application/$application/device/70b3d57ed0000001/event/up"
        assertEquals(listOf(device), ChirpStackV4Adapter.topics(profile))
        val wide = profile.copy(topicPrefix = "eu/", allNodes = true)
        assertEquals(listOf("eu/application/$application/device/+/event/up"), ChirpStackV4Adapter.topics(wide))
        assertEquals(listOf("x"), ChirpStackV4Adapter.topics(profile.copy(topicOverride = "x")))
    }

    @Test
    fun findsTheNodeOfAMessage() {
        val topic = "eu/application/$application/device/70b3d57ed0000001/event/up"
        val json = Fixtures.chirpstack.getValue("lora-sf7")
        assertEquals("70b3d57ed0000001", ChirpStackV4Adapter.deviceOf(raw("", topic)))
        assertEquals("70b3d57ed0000001", ChirpStackV4Adapter.deviceOf(raw(json, "x")))
        assertNull(ChirpStackV4Adapter.deviceOf(raw("{}")))
    }

    /** TC-PR-04. */
    @Test
    fun checksTheFieldsOfAProfile() {
        fun problem(
            field: ProfileField,
            text: String,
        ) = checkNotNull(chirpStackV4Fields[field]).problem(text)
        assertNull(problem(ProfileField.APPLICATION_ID, application))
        assertEquals(FieldProblem.UUID_FORMAT, problem(ProfileField.APPLICATION_ID, "17c82e96"))
        assertNull(problem(ProfileField.DEVICE_IDS, "70B3D57ED0000001"))
        assertEquals(FieldProblem.EUI_FORMAT, problem(ProfileField.DEVICE_IDS, "mapper-1"))
        assertNull(problem(ProfileField.SECRET, ""))
        assertNull(problem(ProfileField.NETWORK_NAME, "any text"))
    }
}
