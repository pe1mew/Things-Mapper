// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** FDS §5.2. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReconnectingLinkTest {
    private val broker = ScriptedTransport()
    private val config = LinkConfig("host", 8883, tls = true, topics = listOf("a", "b"))
    private val lost = LinkError.Transport(TransportProblem.LOST, "reset")

    /** Neither less nor more than the schedule says. */
    private val steady =
        object : Random() {
            override fun nextBits(bitCount: Int) = 0

            override fun nextDouble(
                from: Double,
                until: Double,
            ) = (from + until) / 2
        }

    private fun onLink(
        random: Random = steady,
        test: suspend TestScope.(ReconnectingLink) -> Unit,
    ) = runTest { test(ReconnectingLink(broker, VirtualClock(testScheduler), random)) }

    private fun TestScope.connect(
        link: ReconnectingLink,
        config: LinkConfig = this@ReconnectingLinkTest.config,
    ) = backgroundScope.launch { link.connect(config, Secret("secret")) }.also { runCurrent() }

    private fun TestScope.pass(seconds: Double) {
        testScheduler.advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    private fun message(number: Int) = RawMessage("topic", byteArrayOf(number.toByte()), start)

    @Test
    fun itConnectsSubscribesAndHandsOver() =
        onLink { link ->
            val states = mutableListOf<LinkState>()
            backgroundScope.launch { link.state.collect { states += it } }
            val answers = List(2) { CompletableDeferred<Unit>() }
            broker.onOpen = { answers[0].await() }
            broker.onSubscribe = { answers[1].await() }
            val connecting = connect(link)
            answers.forEach {
                it.complete(Unit)
                runCurrent()
            }
            val expected =
                listOf(LinkState.Disconnected, LinkState.Connecting, LinkState.Subscribing, LinkState.Connected)
            assertEquals(expected, states)
            assertEquals(setOf("a", "b"), broker.last.topics)
            repeat(3) { broker.last.receive(message(it)) }
            link.disconnect()
            assertEquals(LinkState.Disconnected, link.state.value)
            assertTrue(broker.last.isClosed)
            assertTrue(connecting.isCompleted)
            // What had arrived is handed over, and then it ends (FDS-2.1)
            assertEquals(listOf(0, 1, 2), link.messages.toList().map { it.payload[0].toInt() })
        }

    /** TC-IN-10, with a broker that does not come back for an hour. */
    @Test
    fun itTriesAgainEverMoreSlowly() =
        onLink { link ->
            val tries = mutableListOf<Long>()
            broker.onOpen = {
                tries += testScheduler.currentTime
                throw LinkFailure(lost)
            }
            connect(link)
            assertEquals<LinkState>(LinkState.Backoff(lost, attempt = 1), link.state.value)
            testScheduler.advanceTimeBy(60.minutes)
            val pauses = tries.zipWithNext { a, b -> (b - a) / 1000 }
            assertEquals(listOf<Long>(1, 2, 4, 8, 16, 32, 60, 60), pauses.take(8))
            assertTrue(pauses.drop(8).all { it == 60L })
            assertEquals(tries.size, assertIs<LinkState.Backoff>(link.state.value).attempt)
        }

    @Test
    fun thePausesDifferALittle() =
        onLink(Random(1)) { link ->
            val tries = mutableListOf<Long>()
            broker.onOpen = {
                tries += testScheduler.currentTime
                throw LinkFailure(lost)
            }
            connect(link)
            testScheduler.advanceTimeBy(300.minutes)
            val pauses = tries.zipWithNext { a, b -> b - a }.drop(6)
            assertTrue(pauses.all { it in 48_000..72_000 }, "$pauses")
            assertTrue(pauses.min() < 52_000 && pauses.max() > 68_000, "$pauses")
        }

    @Test
    fun aLossStartsAgainAndSubscribesAgain() =
        onLink { link ->
            connect(link)
            pass(5.0)
            broker.last.lose(lost)
            runCurrent()
            assertEquals<LinkState>(LinkState.Backoff(lost, attempt = 1), link.state.value)
            assertTrue(broker.last.isClosed)
            pass(1.0)
            assertEquals(LinkState.Connected, link.state.value)
            assertEquals(2, broker.connections.size)
            assertEquals(setOf("a", "b"), broker.last.topics)
        }

    /** A broker that takes the login and closes at once must not be asked every second. */
    @Test
    fun aConnectionThatDoesNotLastCountsAsAFailure() =
        onLink { link ->
            connect(link)
            listOf(1.0, 2.0, 4.0).forEachIndexed { i, pause ->
                pass(4.9)
                broker.last.lose(lost)
                runCurrent()
                assertEquals<LinkState>(LinkState.Backoff(lost, attempt = i + 1), link.state.value)
                pass(pause)
                assertEquals(LinkState.Connected, link.state.value)
            }
            // One that lasts makes good for all before it, whatever it listens to
            pass(5.0)
            link.changeTopics(listOf("c"))
            runCurrent()
            broker.last.lose(lost)
            runCurrent()
            assertEquals<LinkState>(LinkState.Backoff(lost, attempt = 1), link.state.value)
        }

    /** TC-IN-11. */
    @Test
    fun aRefusalIsFinal() {
        listOf(LinkError.NotAuthorised, LinkError.NoAnswer).forEach { error ->
            onLink { link ->
                val before = broker.attempts
                broker.onOpen = { throw LinkFailure(error) }
                val connecting = connect(link)
                assertEquals<LinkState>(LinkState.Failed(error), link.state.value)
                assertTrue(connecting.isCompleted)
                testScheduler.advanceTimeBy(60.minutes)
                assertEquals(1, broker.attempts - before)
            }
        }
    }

    @Test
    fun aRefusedSubscriptionIsFinal() =
        onLink { link ->
            broker.onSubscribe = { throw LinkFailure(LinkError.SubscriptionRefused) }
            connect(link)
            assertEquals<LinkState>(LinkState.Failed(LinkError.SubscriptionRefused), link.state.value)
            assertTrue(broker.last.isClosed)
        }

    /** The answer to the subscription never comes, because the connection is gone. */
    @Test
    fun aLossWhileItSubscribes() =
        onLink { link ->
            broker.onSubscribe = { awaitCancellation() }
            connect(link)
            assertEquals(LinkState.Subscribing, link.state.value)
            broker.last.lose(lost)
            runCurrent()
            assertEquals<LinkState>(LinkState.Backoff(lost, attempt = 1), link.state.value)
        }

    /** TC-IN-12. */
    @Test
    fun withoutTlsOnlyWithConsent() =
        onLink { link ->
            connect(link, config.copy(tls = false))
            assertEquals<LinkState>(LinkState.Failed(LinkError.PlaintextNotAcknowledged), link.state.value)
            assertEquals(0, broker.attempts)
            val other = ReconnectingLink(broker, VirtualClock(testScheduler))
            connect(other, config.copy(tls = false, insecureAcknowledged = true))
            assertEquals(LinkState.Connected, other.state.value)
        }

    /** FDS-1.1: a node is added or removed during a session. */
    @Test
    fun theTopicsChangeAtOnce() =
        onLink { link ->
            connect(link)
            var before = emptySet<String>()
            broker.onSubscribe = { before = broker.last.topics }
            link.changeTopics(listOf("b", "c"))
            runCurrent()
            assertEquals(setOf("a", "b"), before, "no moment without the old ones before the new ones are there")
            assertEquals(setOf("b", "c"), broker.last.topics)
            assertEquals(LinkState.Connected, link.state.value)
            pass(10.0)
            broker.last.lose(lost)
            pass(1.0)
            assertEquals(setOf("b", "c"), broker.last.topics)
        }

    @Test
    fun aChangeBeforeTheStartCounts() =
        onLink { link ->
            link.changeTopics(listOf("c"))
            connect(link)
            assertEquals(setOf("c"), broker.last.topics)
        }

    @Test
    fun aDisconnectEndsEveryState() {
        val states =
            listOf<
                suspend (
                    Int,
                ) -> Unit,
            >({ awaitCancellation() }, { throw LinkFailure(lost) }, { delay(1.milliseconds) })
        states.forEach { onOpen ->
            onLink { link ->
                broker.onOpen = onOpen
                val connecting = connect(link)
                link.disconnect()
                assertTrue(connecting.isCompleted)
                assertEquals(LinkState.Disconnected, link.state.value)
                val attempts = broker.attempts
                // Also one that would connect only now
                connect(link)
                testScheduler.advanceTimeBy(5.minutes)
                assertEquals(attempts, broker.attempts)
            }
        }
    }

    @Test
    fun whoeverLeavesClosesTheConnection() =
        onLink { link ->
            connect(link).cancelAndJoin()
            assertTrue(broker.last.isClosed)
        }
}
