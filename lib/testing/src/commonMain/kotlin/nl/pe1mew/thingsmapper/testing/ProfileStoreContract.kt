// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.SecretRef
import kotlin.test.Test
import kotlin.test.assertEquals

public abstract class ProfileStoreContract : StorageContract() {
    private val bare = Profile(ProfileId("z"), "Bare", NetworkServerType.TTS_V3, "eu1.cloud.thethings.network", 8883)
    private val full =
        Profile(
            id = ProfileId("a"),
            name = "Full",
            type = NetworkServerType.CHIRPSTACK_V4,
            host = "example.org",
            port = 1883,
            tls = false,
            insecureAcknowledged = true,
            caCertificate = "-----BEGIN CERTIFICATE-----\n",
            applicationId = "app",
            tenantId = "ttn",
            username = "user",
            networkName = "home",
            deviceIds = listOf("node-1", "with \"quotes\", and a comma"),
            allNodes = true,
            positionModes =
                mapOf(
                    "node-1" to NodeMode(PositionMode.NODE, setByUser = false),
                    "node-2" to NodeMode(PositionMode.APP, setByUser = true),
                ),
            topicPrefix = "eu868",
            topicOverride = "a/#",
            contribute = false,
            sendToCustom = false,
            secretRef = SecretRef("profile/a"),
        )

    @Test
    public fun profilesComeBackAsTheyWereInTheOrderOfMaking(): TestResult =
        test {
            profiles.save(bare)
            clock.time = exampleTime(1)
            profiles.save(full)
            clock.time = exampleTime(2)
            profiles.save(bare.copy(name = "Changed"))
            assertEquals(listOf(bare.copy(name = "Changed"), full), profiles.profiles().first())
        }

    @Test
    public fun aProfileIsChangedAsItIsStored(): TestResult =
        test {
            profiles.save(bare)
            profiles.save(full)
            profiles.save(bare.copy(name = "Changed"))
            profiles.update(bare.id) { it.copy(host = it.name) }
            profiles.update(ProfileId("another")) { error("there is none") }
            val expected = setOf(bare.copy(name = "Changed", host = "Changed"), full)
            assertEquals(expected, profiles.profiles().first().toSet())
        }

    @Test
    public fun aSessionOutlivesItsProfile(): TestResult =
        test {
            profiles.save(full)
            sessions.start(exampleSession(profile = full.id.value))
            profiles.delete(full.id)
            assertEquals(emptyList(), profiles.profiles().first())
            assertEquals(listOf(exampleSession(profile = full.id.value)), sessions.sessions().first())
        }
}
