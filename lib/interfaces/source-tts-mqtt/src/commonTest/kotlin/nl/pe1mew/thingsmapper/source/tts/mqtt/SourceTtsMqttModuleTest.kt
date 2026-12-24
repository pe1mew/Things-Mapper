// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.source.tts.mqtt

import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.testing.NetworkSourceContract
import kotlin.test.Test
import kotlin.test.assertEquals

class SourceTtsMqttModuleTest : NetworkSourceContract() {
    override val module: NetworkSourceModule = SourceTtsMqttModule
    override val profile: Profile =
        Profile(
            ProfileId("p"),
            "TTN",
            NetworkServerType.TTS_V3,
            "eu1.cloud.thethings.network",
            8883,
            applicationId = "coverage-test",
            tenantId = "ttn",
            deviceIds = listOf("mapper-1"),
        )

    /** FDS-1.2. */
    @Test
    fun theUserIsTheApplication() {
        val topics = listOf("v3/coverage-test@ttn/devices/mapper-1/up")
        val expected = LinkConfig(profile.host, 8883, tls = true, topics = topics, username = "coverage-test@ttn")
        assertEquals(expected, module.config(profile))
        assertEquals("coverage-test", module.config(profile.copy(tenantId = "")).username)
    }
}
