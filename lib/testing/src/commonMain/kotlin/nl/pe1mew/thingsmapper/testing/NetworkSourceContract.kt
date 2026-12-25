// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** What holds for every module that brings uplinks over MQTT. */
public abstract class NetworkSourceContract : InterfaceModuleContract() {
    abstract override val module: NetworkSourceModule

    /** A profile of the kind that the module serves. */
    protected abstract val profile: Profile

    @Test
    public fun theFormAndTheAdapterServeTheSameProfiles() {
        assertEquals(profile.type, module.adapter.type)
        assertEquals(profile.type, module.fields.type)
    }

    /** The profile's own certificate authority and its consent reach the link (REQ-NF-020). */
    @Test
    public fun theLinkGetsWhatTheProfileSays() {
        val config = module.config(profile.copy(caCertificate = "PEM", insecureAcknowledged = true))
        assertEquals("PEM", config.caCertificate)
        assertEquals(true, config.insecureAcknowledged)
        assertEquals(listOf(profile.host, profile.port, profile.tls), config.run { listOf(host, port, tls) })
        assertEquals(module.adapter.topics(profile), config.topics)
    }

    @Test
    public fun aLinkUsesTheBrokerOfTheShell(): TestResult =
        runTest {
            val broker = ScriptedTransport()
            val link = module.link(InterfaceDeps(TestClock(), broker, EpochNanos(0)))
            launch { link.connect(module.config(profile), Secret("secret")) }
            link.state.first { it == LinkState.Connected }
            assertEquals(module.config(profile).topics.toSet(), broker.last.topics)
            val message = RawMessage("topic", ByteArray(1), EpochNanos(1))
            broker.last.receive(message)
            assertSame(message, link.messages.first())
            link.disconnect()
        }
}
