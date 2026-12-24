// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.TargetConfig
import nl.pe1mew.thingsmapper.core.UploadResult
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.accepts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What every upload target module does the same; its test names the networks that it [carries]. */
public abstract class UploadTargetContract : InterfaceModuleContract() {
    abstract override val module: UploadTargetModule

    /** The network servers of the measurements that this target can carry. */
    protected abstract val carries: Set<NetworkServerType>
    private val config =
        TargetConfig(Secret("https://example.test/up"), listOf(HttpHeader("X-Key", Secret("k {experiment}"))))
    private val measurement = exampleMeasurement().copy(experiment = null)

    private fun from(networkId: String?) = measurement.copy(networkId = networkId)

    @Test
    public fun takesOnlyWhatItCanCarry() {
        val port = module.port
        assertEquals(NetworkServerType.TTS_V3 in carries, port.accepts(from("NS_TTS_V3://ttn@000013")))
        assertEquals(NetworkServerType.CHIRPSTACK_V4 in carries, port.accepts(from("NS_CHIRP://my-network")))
        val carriesAll = carries == NetworkServerType.entries.toSet()
        assertEquals(carriesAll, port.accepts(from(null)), "without a network id")
    }

    @Test
    public fun theRequestGoesWhereTheConfigSays() {
        val request = module.port.build(measurement, exampleSession(), config)
        assertEquals("https://example.test/up", request.url.reveal())
        assertEquals("application/json", request.contentType)
        assertEquals(listOf("X-Key"), request.headers.map { it.name })
        assertIs<JsonObject>(Json.parseToJsonElement(request.body))
    }

    /** FDS-10.5: the verdict does not depend on the target. */
    @Test
    public fun theCheckIsThatOfTheServer() {
        val port = module.port
        val poor = measurement.copy(position = goodPosition.copy(accuracyM = 15.1))
        assertEquals(CheckResult.Pass, port.check(measurement.copy(position = goodPosition)))
        assertEquals(2, assertIs<CheckResult.Withheld>(port.check(poor)).rule)
        assertEquals(CheckResult.Pass, port.check(poor.copy(experiment = "test")))
    }

    @Test
    public fun understandsAnAnswer() {
        assertEquals(UploadResult.Done, module.port.classify(uploadAnswer(200, """{"success":true}""")))
        assertEquals(UploadResult.Retry, module.port.classify(HttpAnswer.NoAnswer("timeout")))
        val refusal = uploadAnswer(200, """{"success":false,"message":"accuracy too low"}""")
        assertEquals(UploadResult.Rejected("accuracy too low"), module.port.classify(refusal))
    }

    private companion object {
        val goodPosition = examplePosition().copy(accuracyM = 4.0, hdop = 0.9, satellites = 9)
    }
}
