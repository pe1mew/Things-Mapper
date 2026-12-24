// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import nl.pe1mew.thingsmapper.core.UplinkAdapter
import nl.pe1mew.thingsmapper.format.chirpstack.ChirpStackV4Adapter
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.goldenMeasurement
import nl.pe1mew.thingsmapper.testing.jsonDifferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The uploads of all test messages, compared with those that `golden.py` made without this code. */
class GoldenUploadsTest {
    private fun payload(
        adapter: UplinkAdapter,
        message: String,
    ): JsonObject = IngressPayloadBuilder.build(goldenMeasurement(adapter, message), exampleSession())

    private fun compare(
        adapter: UplinkAdapter,
        messages: Map<String, String>,
        golden: Map<String, String>,
    ) {
        assertTrue(golden.size >= 20)
        golden.forEach { (name, expected) ->
            val actual = payload(adapter, messages.getValue(name)).toString()
            assertEquals(emptyList(), jsonDifferences(expected, actual), name)
        }
    }

    /** TC-UP-01, TC-UP-19. */
    @Test
    fun ofTheThingsStack() = compare(TtsV3Adapter, Fixtures.tts + Fixtures.upstreamFixtures, Fixtures.goldenIngress)

    /** TC-UP-01, TC-UP-19. */
    @Test
    fun ofChirpStack() = compare(ChirpStackV4Adapter, Fixtures.chirpstack, Fixtures.goldenIngressChirpstack)

    /**
     * TC-UP-02: the same as TTN Mapper v3 but for what document 09 says is on purpose: nanoseconds, no value
     * where v3 sends 0 or the text "null", more members, and another user agent.
     */
    @Test
    fun likeThoseOfTtnMapper() {
        assertEquals(6, Fixtures.goldenTtnmapperV3.size)
        Fixtures.goldenTtnmapperV3.forEach { (name, expected) ->
            val actual = payload(TtsV3Adapter, Fixtures.upstreamFixtures.getValue(name)).asTtnMapperSendsIt()
            // Without a time of the gateway it takes that of the phone, which no file can hold
            val byPhone = Regex("^.gateways\\[\\d+]\\.time: null, .*")
            val differences = jsonDifferences(expected, actual.toString()).filterNot(byPhone::matches)
            assertEquals(emptyList(), differences, name)
        }
    }

    private fun JsonObject.asTtnMapperSendsIt(): JsonObject {
        val gateways = getValue("gateways").jsonArray.map { it.jsonObject.gatewayAsTtnMapper() }
        val home = mapOf("network_id" to JsonPrimitive("NS_TTS_V3://null@null"), "port" to JsonPrimitive(0))
        val known = this - setOf("satellites", "hdop") + ("gateways" to JsonArray(gateways))
        return JsonObject(home + known + ("useragent" to JsonPrimitive("Android16 App1:1.0"))).inMilliseconds()
    }

    private fun JsonObject.gatewayAsTtnMapper(): JsonObject {
        val zero = listOf("latitude", "longitude", "altitude", "location_accuracy").associateWith { JsonPrimitive(0) }
        val home = mapOf("network_id" to JsonPrimitive("NS_TTS_V3://null@null"))
        return JsonObject(home + zero + this - setOf("fine_timestamp", "fine_timestamp_encrypted")).inMilliseconds()
    }

    private fun JsonObject.inMilliseconds() =
        JsonObject(mapValues { (name, value) -> if (name == "time") value.wholeMilliseconds() else value })

    private fun JsonElement.wholeMilliseconds(): JsonElement =
        JsonPrimitive(checkNotNull((this as JsonPrimitive).longOrNull) / NANOS_IN_MILLI * NANOS_IN_MILLI)

    /** What a server in Go would refuse: 30.0 is not a whole number there. */
    @Test
    fun wholeNumbersAreWrittenAsSuch() {
        val whole =
            setOf("time", "port", "counter", "frequency", "bandwidth", "spreading_factor", "bit_rate", "satellites")
        val ofGateway = setOf("antenna_index", "time", "timestamp", "channel", "altitude", "location_accuracy")
        Fixtures.goldenIngress.keys.forEach { name ->
            val message = Fixtures.tts[name] ?: Fixtures.upstreamFixtures.getValue(name)
            val payload = payload(TtsV3Adapter, message)
            val gateways = payload.getValue("gateways").jsonArray.map { it.jsonObject }
            val numbers =
                payload.filterKeys { it in whole } +
                    gateways.flatMap { it.filterKeys { it in ofGateway }.entries }.associate { it.key to it.value }
            numbers.forEach { (member, value) ->
                val text = (value as JsonPrimitive).content
                assertTrue(value.doubleOrNull != null && text.all { it.isDigit() || it == '-' }, "$name $member $text")
            }
        }
    }

    private companion object {
        const val NANOS_IN_MILLI = 1_000_000
    }
}
