// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.testing.BrokerSettings
import nl.pe1mew.thingsmapper.testing.FakeBroker
import nl.pe1mew.thingsmapper.testing.TestBroker
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** With a broker that also does what Mosquitto cannot be told to do. */
class MqttTransportTest : MqttContract() {
    override fun broker(settings: BrokerSettings): TestBroker = FakeBroker(settings)

    private fun problem(error: LinkError) = assertIs<LinkError.Transport>(error).problem

    /** FDS-3.1. */
    @Test
    fun theLoginIsAsDesigned() =
        onBroker { broker ->
            broker as FakeBroker
            val link = link()
            connect(link, broker.config())
            link.connected()
            val login = broker.logins.single()
            assertEquals(listOf<Any?>(4, true, 30), login.run { listOf(protocol, isClean, keepAlive) })
            assertEquals(USER to "a password", login.user to login.password)
            assertTrue(Regex("thingsmapper-[a-z2-7]{8}").matches(login.clientId), login.clientId)
            assertEquals(listOf(TOPIC), broker.topics)
            val other = link()
            connect(other, broker.config())
            other.connected()
            assertTrue(broker.logins[1].clientId != login.clientId)
        }

    @Test
    fun aRefusedTopicIsFinal() =
        onBroker { broker ->
            (broker as FakeBroker).refusedTopic = TOPIC
            val link = link()
            link.connect(broker.config().copy(topics = listOf("another", TOPIC)), password)
            assertEquals<LinkState>(LinkState.Failed(LinkError.SubscriptionRefused), link.state.value)
        }

    /** The server is starting up, for example: no reason to end a session. */
    @Test
    fun aServerThatIsNotAvailableIsAskedAgain() =
        onBroker { broker ->
            (broker as FakeBroker).answer = 3
            val link = link()
            connect(link, broker.config())
            assertEquals(TransportProblem.SERVER_UNAVAILABLE, problem(link.fails()))
            broker.answer = 0
            link.connected()
        }

    /** 5 is "not authorised"; 4, a bad password, is in the contract. */
    @Test
    fun aLoginThatIsNotAllowedIsFinal() =
        onBroker { broker ->
            (broker as FakeBroker).answer = 5
            val link = link()
            link.connect(broker.config(), password)
            assertEquals<LinkState>(LinkState.Failed(LinkError.NotAuthorised), link.state.value)
        }

    /** TC-PR-06: each step that can fail has a name of its own. */
    @Test
    fun everyFailureHasAName() =
        onBroker { broker ->
            val free = ServerSocket(0).use { it.localPort }
            val silent = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
            val config = broker.config()
            val expected =
                listOf(
                    config.copy(host = "nowhere.invalid") to TransportProblem.HOST_NOT_FOUND,
                    config.copy(port = free) to TransportProblem.UNREACHABLE,
                    config.copy(port = silent.localPort) to TransportProblem.TIMEOUT,
                    config.copy(port = silent.localPort, tls = false, insecureAcknowledged = true) to
                        TransportProblem.TIMEOUT,
                )
            val found = expected.map { (config, _) -> tried(config) }
            assertEquals(expected.map { it.second }, found.map(::problem), "$found")
            silent.close()
        }

    /** TLS with a broker that speaks none, and the other way round. */
    @Test
    fun oneSideWithoutTls() {
        onBroker(BrokerSettings()) { broker ->
            assertTrue(problem(tried(broker.config())) in setOf(TransportProblem.TLS, TransportProblem.LOST))
        }
        onBroker { broker ->
            assertEquals(TransportProblem.LOST, problem(tried(broker.config(tls = false))))
        }
    }

    private suspend fun tried(config: LinkConfig): LinkError =
        coroutineScope {
            val link = link(timeout = 700.milliseconds)
            connect(link, config)
            link.fails().also { link.disconnect() }
        }

    /** A profile with an authority of its own still knows the public ones. */
    @Test
    fun anAuthorityOfTheProfileComesOnTop() {
        val public = Certificates(null).trust(null).acceptedIssuers.toSet()
        val all = Certificates(null).trust(authority.certificatePem()).acceptedIssuers.toSet()
        assertTrue(public.isNotEmpty())
        assertEquals(public + authority.certificate, all)
    }

    /** FDS-2.1: *Stop* waits 2 s at most. */
    @Test
    fun itStopsAtOnceInEveryState() =
        onBroker { broker ->
            val silent = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
            val configs = listOf(broker.config(), broker.config().copy(port = silent.localPort))
            configs.forEachIndexed { i, config ->
                val link = link()
                val connecting = connect(link, config)
                if (i == 0) link.connected() else link.state.first { it == LinkState.Connecting }
                delay(200)
                assertEquals(1, (broker as FakeBroker).topics.size + i)
                withTimeout(2.seconds) {
                    link.disconnect()
                    connecting.join()
                    assertEquals(emptyList(), link.messages.toList())
                    // Nothing stays open behind it
                    while (broker.topics.isNotEmpty()) delay(5)
                }
            }
            silent.close()
        }

    /** The login is under way at the *Stop*, and the broker accepts it a moment later. */
    @Test
    fun aLateWelcomeLeavesNothingOpen() =
        onBroker { broker ->
            (broker as FakeBroker).patience = 500
            val link = link()
            connect(link, broker.config())
            while (broker.logins.isEmpty()) delay(5)
            link.disconnect()
            assertEquals(0, broker.admitted)
            while (broker.admitted == 0) delay(5)
            while (broker.guests > 0) delay(5)
        }
}
