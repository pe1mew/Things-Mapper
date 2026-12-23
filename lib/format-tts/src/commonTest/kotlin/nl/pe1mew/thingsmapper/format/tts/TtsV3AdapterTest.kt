// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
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

class TtsV3AdapterTest {
    private val arrival = time("2026-12-01T10:00:01.5Z")
    private val profile =
        Profile(
            id = ProfileId("p"),
            name = "TTN",
            type = NetworkServerType.TTS_V3,
            host = "eu1.cloud.thethings.network",
            port = 8883,
            applicationId = "a",
            tenantId = "ttn",
            deviceIds = listOf("d1", "d2"),
        )
    private val home = "NS_TTS_V3://ttn@000013"

    private fun time(text: String): EpochNanos = checkNotNull(Rfc3339.parse(text))

    private fun message(name: String) = checkNotNull(Fixtures.tts[name] ?: Fixtures.upstreamFixtures[name]) { name }

    private fun raw(
        json: String,
        topic: String? = null,
    ) = RawMessage(topic, json.encodeToByteArray(), arrival)

    private fun parse(json: String) = TtsV3Adapter.parse(raw(json), profile)

    private fun uplink(name: String): ParsedUplink {
        val parsed = assertIs<ParseResult.Parsed>(parse(message(name)), name)
        assertEquals(emptyList(), parsed.malformed, name)
        return parsed.uplink
    }

    /** TC-IN-01. */
    @Test
    fun readsEveryField() {
        val expected =
            ParsedUplink(
                device = DeviceIds("coverage-test", "mapper-1", Eui.parse("70B3D57ED0000001")),
                time = time("2026-12-01T10:00:00.987654321Z"),
                receptionTime = time("2026-12-01T10:00:00.781234567Z"),
                radio = RadioParams(Hz(868_100_000), Modulation.LORA, Hz(125_000), 8, codingRate = "4/5"),
                receptions =
                    listOf(
                        Reception(
                            gatewayId = "test-gateway-1",
                            networkId = home,
                            gatewayEui = Eui.parse("0000000000000001"),
                            antennaIndex = 1,
                            time = time("2026-12-01T10:00:00.712345678Z"),
                            timestamp = 4_294_967_295,
                            fineTimestamp = 712_345_678,
                            channelIndex = 3,
                            rssi = Dbm(-97.0),
                            signalRssi = Dbm(-99.0),
                            snr = Db(7.5),
                            location = GatewayLocation(52.1, 5.2, alt = 30.0, source = "SOURCE_REGISTRY"),
                        ),
                    ),
                nodePosition = NodePosition.Missing(NoPositionReason.NOT_DECODED),
                networkId = home,
                fPort = 1,
                fCnt = 42,
            )
        assertEquals(expected, uplink("lora-sf8"))
    }

    /** TC-IN-01. */
    @Test
    fun readsEveryUplinkOfTheFixtures() {
        val others = setOf("simulated", "join-accept")
        val names = Fixtures.tts.keys - others + Fixtures.upstreamFixtures.keys.filter { it.startsWith("tts-") }
        assertTrue(names.size >= 12)
        names.forEach { name ->
            val uplink = uplink(name)
            assertTrue(uplink.radio.modulation != null && uplink.radio.frequency != null, name)
            assertTrue(uplink.receptions.all { it.rssi != null && it.time != null }, name)
            assertTrue(uplink.receptions.none { it.gatewayId == "packetbroker" }, name)
        }
    }

    /** TC-IN-01, TC-IN-03, TC-PO-11: messages of a real node, on every spreading factor. */
    @Test
    fun readsTheRecordedMessages() {
        val names = Fixtures.tts.keys.filter { it.startsWith("recorded-") }
        assertTrue(names.size >= 12)
        assertEquals((7..12).toSet(), names.map { uplink(it).radio.spreadingFactor }.toSet())
        names.forEach { name ->
            val uplink = uplink(name)
            assertEquals(message(name).split("\"gateway_ids\"").size - 1, uplink.receptions.size, name)
            assertEquals(1, uplink.receptions.count { it.viaPacketBroker }, name)
            assertTrue(uplink.receptions.all { it.gatewayId.startsWith("gateway-") }, name)
            // The last one in the message is that of the uplink, after those of the gateways
            val received = Regex("\"received_at\": \"([^\"]+)\"").findAll(message(name)).last().groupValues[1]
            assertEquals(time(received), uplink.receptionTime, name)
            assertIs<NodePosition.Found>(uplink.nodePosition, name)
        }
    }

    @Test
    fun readsEveryModulation() {
        assertEquals("4/6", uplink("lora-sf9-coding-rate-in-settings").radio.codingRate)
        val fsk = uplink("fsk")
        assertEquals(RadioParams(Hz(868_100_000), Modulation.FSK, bitRate = 50_000), fsk.radio)
        assertNull(fsk.receptions.single().snr)
        val lrFhss = uplink("lr-fhss")
        assertEquals(
            RadioParams(Hz(868_100_000), Modulation.LR_FHSS, Hz(137_000), codingRate = "1/3"),
            lrFhss.radio,
        )
        assertEquals("q83vEjRWeJA=", lrFhss.receptions.single().encryptedFineTimestamp)
        assertEquals("2", lrFhss.receptions.single().encryptedFineTimestampKeyId)
    }

    /** TC-IN-03: the hub gives way to the gateway of the forwarder. */
    @Test
    fun namesTheGatewayBehindPacketBroker() {
        val (own, forwarded) = uplink("lora-sf10-packet-broker-gateway").receptions
        assertFalse(own.viaPacketBroker)
        assertEquals(home, own.networkId)
        assertTrue(forwarded.viaPacketBroker)
        assertEquals("acme-roof", forwarded.gatewayId)
        assertEquals(Eui.parse("000000000000000A"), forwarded.gatewayEui)
        assertEquals("NS_TTS_V3://acme@000013", forwarded.networkId)
    }

    /** TC-IN-03. */
    @Test
    fun dropsAForwarderThatNamesNoGateway() {
        val reception = uplink("lora-sf11-packet-broker-only").receptions.single()
        assertEquals("eui-000000000000000b", reception.gatewayId)
        assertEquals(Eui.parse("000000000000000B"), reception.gatewayEui)
        assertEquals("NS_TTS_V3://city@C0002F", reception.networkId)
        assertEquals(emptyList(), uplink("tts-packet-broker-ttnv2").receptions)
        assertEquals(2, uplink("tts-packet-broker").receptions.size)
    }

    /** TC-IN-03, TC-IN-04. */
    @Test
    fun namesTheNetworkOfTheForwarder() {
        val v2 =
            message("lora-sf11-packet-broker-only").replace("\"city\"", "\"ttnv2\"")
        val reception = assertIs<ParseResult.Parsed>(parse(v2)).uplink.receptions.single()
        assertEquals("thethingsnetwork.org", reception.networkId)
        assertEquals("NS_TTS_V3://ttn@000013", networkId("ttn", "13"))
        assertEquals("NS_TTS_V3://@C0002F", networkId(null, "c0002f"))
        assertNull(networkId("ttn", null))
        assertNull(networkId("ttn", "no hex"))
    }

    @Test
    fun keepsAnImpossibleGatewayLocationAsItIs() {
        val location = uplink("lora-sf12-null-island").receptions.single().location
        assertEquals(GatewayLocation(0.01, 0.0, source = "SOURCE_REGISTRY"), location)
        assertFalse(checkNotNull(location).isValid)
    }

    /** The server leaves out what is 0. */
    @Test
    fun theFirstUplinkHasCounterZeroAndMayHaveNoPort() {
        val uplink = uplink("first-uplink-mac-only")
        assertEquals(0, uplink.fCnt)
        assertNull(uplink.fPort)
        assertNull(uplink.device.devEui)
    }

    /** TC-RU-09. */
    @Test
    fun anUplinkWithoutAGatewayIsAnUplink() {
        assertEquals(emptyList(), uplink("without-gateway").receptions)
    }

    /** TC-IN-05. */
    @Test
    fun readsNumbersInStringsAndSkipsNewMembers() {
        val uplink = uplink("cayenne-position-numbers-as-strings")
        assertEquals(65_536, uplink.fCnt)
        assertEquals(2, uplink.fPort)
        assertEquals(NodePosition.Found(52.0901, 5.1214, alt = 4.5), uplink.nodePosition)
    }

    /** TC-IN-05: a value that cannot be read costs only itself. */
    @Test
    fun anUnreadableValueIsAbsentAndNamed() {
        val json = message("lora-sf8").replace("-97", "\"weak\"").replace("70B3D57ED0000001", "x")
        val parsed = assertIs<ParseResult.Parsed>(parse(json))
        val names = listOf("end_device_ids.dev_eui", "rssi", "channel_rssi")
        assertEquals(names, parsed.malformed.map { it.removePrefix("uplink_message.rx_metadata[0].") })
        assertNull(
            parsed.uplink.receptions
                .single()
                .rssi,
        )
        assertEquals(42, parsed.uplink.fCnt)
    }

    /** TC-PO-11. */
    @Test
    fun theReceptionTimeIsThatOfTheNetworkServer() {
        val uplink = uplink("without-reception-time")
        assertEquals(time("2026-12-01T10:00:00.987654321Z"), uplink.receptionTime)
        assertEquals(uplink.time, uplink.receptionTime)
        assertNull(uplink.networkId)
        assertFalse(uplink.timeEstimated)
    }

    /** TC-PO-11. */
    @Test
    fun withoutAnyTimeTheArrivalCounts() {
        val json = message("without-reception-time").replace("received_at", "unknown").replace("\"time\"", "\"t\"")
        val uplink = assertIs<ParseResult.Parsed>(parse(json)).uplink
        assertEquals(arrival, uplink.time)
        assertNull(uplink.receptionTime)
        assertEquals(arrival, uplink.receptions.single().time)
        assertTrue(uplink.timeEstimated)
    }

    @Test
    fun aGatewayWithoutAClockTakesTheTimeOfTheUplink() {
        val uplink = uplink("tts-one-gateway")
        assertEquals(time("2021-01-16T14:41:16.587539527Z"), uplink.receptions.single().time)
        assertTrue(uplink.timeEstimated)
        assertEquals(50.889433333333336, assertIs<NodePosition.Found>(uplink.nodePosition).lat)
    }

    /** TC-IN-08. */
    @Test
    fun aSimulatedUplinkIsIgnored() {
        assertEquals(ParseResult.Ignored(IgnoreReason.SIMULATED), parse(message("simulated")))
        assertEquals(ParseResult.Ignored(IgnoreReason.NO_UPLINK), parse(message("join-accept")))
    }

    /** TC-IN-06. */
    @Test
    fun anythingElseIsAnError() {
        assertEquals(ParseError.NOT_JSON, assertIs<ParseResult.Error>(parse("{")).reason)
        val other = Fixtures.chirpstack.getValue("lora-sf7")
        assertEquals(ParseError.NO_DEVICE, assertIs<ParseResult.Error>(parse(other)).reason)
    }

    /** TC-PR-01, TC-PR-02. */
    @Test
    fun derivesUsernameAndTopics() {
        assertEquals("a@ttn", TtsV3Adapter.username(profile))
        assertEquals(listOf("v3/a@ttn/devices/d1/up", "v3/a@ttn/devices/d2/up"), TtsV3Adapter.topics(profile))
        assertEquals(listOf("v3/a@ttn/devices/+/up"), TtsV3Adapter.topics(profile.copy(allNodes = true)))
        val single = profile.copy(tenantId = "", deviceIds = listOf("d1"))
        assertEquals("a", TtsV3Adapter.username(single))
        assertEquals(listOf("v3/a/devices/d1/up"), TtsV3Adapter.topics(single))
        assertEquals(listOf("my/topic"), TtsV3Adapter.topics(profile.copy(topicOverride = "my/topic")))
    }

    @Test
    fun findsTheNodeOfAMessage() {
        val json = message("lora-sf8")
        assertEquals("d1", TtsV3Adapter.deviceOf(raw("", topic = "v3/a@ttn/devices/d1/up")))
        assertEquals("mapper-1", TtsV3Adapter.deviceOf(raw(json, topic = "my/topic")))
        assertEquals("mapper-1", TtsV3Adapter.deviceOf(raw(json)))
        assertNull(TtsV3Adapter.deviceOf(raw("{}")))
    }
}
