// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.ScriptedAdapter
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** FDS-1.4; the outcomes of a real broker are in `net` (TC-PR-06). */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionTestTest {
    private val broker = ScriptedTransport()
    private val messages = ScriptedAdapter()
    private val profile =
        Profile(ProfileId("p"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("node-1"))

    private val source =
        object : NetworkSourceModule {
            override val id = InterfaceId("source-fake")
            override val adapter =
                object : UplinkAdapter by messages {
                    override fun topics(profile: Profile) = if (profile.allNodes) listOf("+") else profile.deviceIds
                }
            override val fields = ProfileFieldSpec(NetworkServerType.TTS_V3, emptyList())

            override fun config(profile: Profile) = adapter.mqttConfig(profile, null)

            override fun link(deps: InterfaceDeps) = ReconnectingLink(deps.mqtt, deps.clock)
        }

    private val states = mutableListOf<ConnectionTestState>()

    private fun TestScope.run() =
        launch {
            ConnectionTest(source, InterfaceDeps(VirtualClock(testScheduler), broker, EpochNanos(0)))
                .run(profile, Secret("secret"))
                .collect { states += it }
        }.also { runCurrent() }

    private fun TestScope.receive(
        device: String,
        result: ParseResult,
    ) {
        broker.last.receive(messages.message(device, result, start))
        runCurrent()
    }

    @Test
    fun theFirstFailureEndsTheTest() {
        val transport = LinkError.Transport(TransportProblem.HOST_NOT_FOUND, "host")
        listOf(transport, LinkError.Certificate("CN=a", "CN=b"), LinkError.NotAuthorised).forEach { error ->
            runTest {
                val before = broker.attempts
                broker.onOpen = { throw LinkFailure(error) }
                val test = run()
                assertTrue(test.isCompleted)
                assertEquals(error, states.last().failure)
                assertEquals(1, broker.attempts - before)
            }
        }
    }

    @Test
    fun itListensToAllNodes() =
        runTest {
            val test = run()
            assertEquals(setOf("+"), broker.last.topics)
            val own = NodePosition.Found(53.0, 7.0)
            receive("node-1", ParseResult.Parsed(uplink()))
            receive("node-2", ParseResult.Parsed(uplink(nodePosition = own)))
            receive("node-1", ParseResult.Parsed(uplink(listOf(reception(-80.0).copy(gatewayId = "gw-2")))))
            receive("node-3", ParseResult.Ignored(IgnoreReason.NO_UPLINK))
            val gateways = setOf("eui-b827ebfffe123456")
            val expected =
                listOf(
                    HeardNode("node-2", 1, gateways, own),
                    HeardNode("node-1", 2, gateways + "gw-2", NodePosition.Missing(NoPositionReason.NOT_DECODED)),
                )
            assertEquals(expected, states.last().nodes)
            test.cancelAndJoin()
            assertTrue(broker.last.isClosed)
        }

    @Test
    fun aMessageThatCannotBeReadIsAnOutcome() =
        runTest {
            val test = run()
            val error = ParseResult.Error(ParseError.CHIRPSTACK_V3, "{}")
            receive("node-1", error)
            assertEquals(error, states.last().unreadable)
            assertEquals(null, states.last().failure)
            test.cancelAndJoin()
        }

    /** TC-PR-19. */
    @Test
    fun nothingHeardIsNoFailure() =
        runTest {
            val test = run()
            testScheduler.advanceTimeBy(59.seconds)
            assertFalse(states.last().nothingHeardYet)
            testScheduler.advanceTimeBy(2.seconds)
            assertTrue(states.last().nothingHeardYet)
            testScheduler.advanceTimeBy(30.seconds)
            receive("node-1", ParseResult.Parsed(uplink()))
            assertFalse(states.last().nothingHeardYet)
            test.cancelAndJoin()
        }

    @Test
    fun aLossAfterItWorkedIsNoFailure() =
        runTest {
            val test = run()
            broker.last.lose(LinkError.Transport(TransportProblem.LOST, "reset"))
            runCurrent()
            assertEquals(null, states.last().failure)
            testScheduler.advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(LinkState.Connected, states.last().link)
            assertEquals(2, broker.attempts)
            test.cancelAndJoin()
        }
}
