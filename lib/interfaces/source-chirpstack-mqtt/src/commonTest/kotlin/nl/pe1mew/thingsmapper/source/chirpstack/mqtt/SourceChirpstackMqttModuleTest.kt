// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.source.chirpstack.mqtt

import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.testing.NetworkSourceContract
import kotlin.test.Test
import kotlin.test.assertEquals

class SourceChirpstackMqttModuleTest : NetworkSourceContract() {
    override val module: NetworkSourceModule = SourceChirpstackMqttModule
    override val profile: Profile =
        Profile(
            ProfileId("p"),
            "Lab",
            NetworkServerType.CHIRPSTACK_V4,
            "chirpstack.lab.example",
            1883,
            tls = false,
            insecureAcknowledged = true,
            applicationId = "17c82e96-0000-4000-8000-d5e6e0a1c7b1",
            deviceIds = listOf("70b3d57ed0000001"),
        )

    /** FDS-1.3: a broker may know no users. */
    @Test
    fun theUserIsOptional() {
        val topic = "application/17c82e96-0000-4000-8000-d5e6e0a1c7b1/device/70b3d57ed0000001/event/up"
        val expected =
            LinkConfig(profile.host, 1883, tls = false, topics = listOf(topic), insecureAcknowledged = true)
        assertEquals(expected, module.config(profile))
        assertEquals(expected, module.config(profile.copy(username = "")))
        assertEquals("mapper", module.config(profile.copy(username = "mapper")).username)
    }
}
