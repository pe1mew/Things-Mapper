// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v3

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.goldenMeasurement
import nl.pe1mew.thingsmapper.testing.jsonDifferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-UP-24. */
class UplinkMessagePayloadBuilderTest {
    private fun JsonObject.child(name: String): JsonObject = getValue(name).jsonObject

    @Test
    fun isLikeTheGoldenFiles() {
        assertTrue(Fixtures.goldenUplink.size >= 20)
        Fixtures.goldenUplink.forEach { (name, expected) ->
            val message = Fixtures.tts[name] ?: Fixtures.upstreamFixtures.getValue(name)
            val actual = UplinkMessagePayloadBuilder.build(goldenMeasurement(TtsV3Adapter, message))
            assertEquals(emptyList(), jsonDifferences(expected, actual.toString()), name)
        }
    }

    /** REQ-NF-007: nothing about the installation, the experiment or the network's own numbers. */
    @Test
    fun carriesNothingElse() {
        val text = UplinkMessagePayloadBuilder.build(exampleMeasurement()).toString()
        listOf("userid", "experiment", "cluster_id", "frm_payload", "fine_timestamp", "0b0f6b1e").forEach {
            assertFalse(it in text, it)
        }
    }

    @Test
    fun whatIsNotKnownIsLeftOut() {
        val bare =
            exampleMeasurement(position = null, receptions = emptyList())
                .copy(
                    radio = RadioParams(null, Modulation.LR_FHSS, null, null, null, null),
                    networkId = null,
                    fPort = null,
                )
        val uplink = UplinkMessagePayloadBuilder.build(bare).child("uplink_message")
        assertEquals(setOf("f_cnt", "rx_metadata", "received_at"), uplink.keys)
    }
}
