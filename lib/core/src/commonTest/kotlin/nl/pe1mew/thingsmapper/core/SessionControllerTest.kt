// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.testing.ScriptedAdapter
import nl.pe1mew.thingsmapper.testing.ScriptedLink
import nl.pe1mew.thingsmapper.testing.exampleItem
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SessionControllerTest {
    private val byNode = mapOf("node-1" to NodeMode(PositionMode.NODE, setByUser = false))

    private suspend fun SessionBed.assertEnded(by: SessionEnd) {
        pass(Duration.ZERO)
        assertEquals(by, sessionRow().endedBy)
        assertTrue(clock.now() - checkNotNull(sessionRow().endedAt) <= aMoment)
        assertEquals(LinkState.Disconnected, link.state.value)
        assertEquals(SourceStatus.Stopped, source.status.value)
    }

    /** TC-SE-01. */
    @Test
    fun aSessionStartsRunsAndStops() =
        onBed {
            start()
            assertEquals(SessionState.Running(session), controller.state.value)
            assertEquals(mapOf<BindingId, LinkState>(BindingId("b1") to LinkState.Connected), controller.links.value)
            assertEquals(listOf("node-1"), link.config?.topics)
            assertNull(sessionRow().endedAt)
            assertEquals(listOf(0), uploads.sessions, "the uploads know of a session before its first item")
            assertFalse(controller.start(session("another"), listOf(binding())))
            receive(seconds = 0.0)
            pass(5.seconds)
            controller.stop()
            assertEnded(SessionEnd.STOP)
            assertEquals(1, diagnostics.counters.value.messages)
            pass(aMoment)
            val summary = StopSummary(session.id, notSent = 0)
            assertEquals(
                listOf(
                    SessionState.Idle(),
                    SessionState.Running(session),
                    SessionState.Idle(summary),
                ),
                states.filter { it !is SessionState.Starting && it !is SessionState.Stopping },
            )
            // Nothing to stop any more
            controller.stop()
            controller.stop(BindingId("b1"))
            // The next one starts at 0
            receiveNothingInANewSession()
        }

    private suspend fun SessionBed.receiveNothingInANewSession() {
        val next = session.copy(id = SessionId("s2"))
        assertTrue(controller.start(next, listOf(binding(link = ScriptedLink()))))
        pass(aMoment)
        assertEquals(SessionState.Running(next), controller.state.value)
        assertEquals(Counters(), diagnostics.counters.value)
        controller.stop()
    }

    /** TC-SE-01. */
    @Test
    fun itRunsWithTheFirstUsefulThing() =
        onBed {
            link = ScriptedLink(atConnect = null)
            start()
            assertEquals(SessionState.Starting(session), controller.state.value)
            fix()
            assertEquals(SessionState.Running(session), controller.state.value)
        }

    /** TC-SE-01. */
    @Test
    fun stopWhileItStarts() =
        onBed {
            link = ScriptedLink(atConnect = null)
            assertTrue(controller.start(session, listOf(binding())))
            // Before anything has happened
            controller.stop()
            assertEnded(SessionEnd.STOP)
            assertTrue(states.none { it is SessionState.Running })
        }

    /** TC-SE-01: each cause that a link has. */
    @Test
    fun aLinkThatIsRefusedEndsTheSession() {
        listOf(LinkError.NotAuthorised, LinkError.SubscriptionRefused, LinkError.NoAnswer).forEach { error ->
            onBed {
                link = ScriptedLink(LinkState.Failed(error))
                start()
                pass(aMoment)
                val expected = SessionState.Error(session, SessionError.Link(BindingId("b1"), error))
                assertEquals<SessionState>(expected, controller.state.value)
                assertEnded(SessionEnd.ERROR)
                controller.close()
                assertEquals<SessionState>(SessionState.Idle(), controller.state.value)
            }
        }
    }

    /** An error is no stop: what waits for upload goes on waiting. */
    @Test
    fun anErrorSettlesAndKeepsTheQueue() =
        onBed {
            start()
            fix()
            pass(500.milliseconds)
            receive(seconds = 0.4)
            link.state.value = LinkState.Backoff(LinkError.Transport(TransportProblem.LOST, "reset"))
            pass(aMoment)
            assertEquals(SessionState.Running(session), controller.state.value)
            link.state.value = LinkState.Connected
            pass(aMoment)
            assertEquals(1, diagnostics.counters.value.reconnects)
            link.state.value = LinkState.Failed(LinkError.NotAuthorised)
            pass(aMoment)
            assertIs<SessionState.Error>(controller.state.value)
            assertEquals(PositionMethod.NEAREST, stored().single().position?.method)
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
            assertTrue("LINK Tries again: Transport(problem=LOST, message=reset)" in log())
        }

    /** TC-SE-01. */
    @Test
    fun aWithdrawnPermissionEndsTheSession() =
        onBed {
            start()
            fix()
            source.status.value = SourceStatus.Unavailable(SourceProblem.SWITCHED_OFF)
            pass(aMoment)
            assertIs<SessionState.Running>(controller.state.value)
            source.status.value = SourceStatus.Unavailable(SourceProblem.NO_PERMISSION)
            pass(aMoment)
            val expected = SessionState.Error(session, SessionError.PermissionWithdrawn)
            assertEquals<SessionState>(expected, controller.state.value)
            assertEquals(SessionEnd.ERROR, sessionRow().endedBy)
        }

    /** FDS-4.6: refused for a node that was added; the others go on. */
    @Test
    fun aPermissionThatWasNeverThereEndsNothing() =
        onBed {
            source.atStart = SourceStatus.Unavailable(SourceProblem.NO_PERMISSION)
            start()
            receive(seconds = 0.0)
            assertIs<SessionState.Running>(controller.state.value)
            assertNull(stored().single().position)
        }

    /** TC-SE-01. */
    @Test
    fun aDatabaseThatFailsEndsTheSession() =
        onBed {
            start()
            fix()
            receive(seconds = 0.0)
            memory.beforeWrite = { error("disk full") }
            receive(seconds = 0.1)
            pass(aMoment)
            val expected = SessionState.Error(session, SessionError.Storage("disk full"))
            assertEquals<SessionState>(expected, controller.state.value)
            // The next start closes it, with its provisional point
            memory.beforeWrite = {}
            assertNull(sessionRow().endedAt)
            assertEquals(1, stores.measurements.provisional(session.id).size)
            controller.close()
            assertTrue(controller.start(session.copy(id = SessionId("s2")), listOf(binding(link = ScriptedLink()))))
        }

    @Test
    fun aDatabaseThatFailsAtTheStopIsAnError() =
        onBed {
            start()
            memory.beforeWrite = { error("disk full") }
            controller.stop()
            val expected = SessionState.Error(session, SessionError.Storage("disk full"))
            assertEquals<SessionState>(expected, controller.state.value)
            assertNull(sessionRow().endedAt)
        }

    @Test
    fun aSessionThatCannotBeStoredEndsAtOnce() =
        onBed {
            stores.sessions.start(session)
            assertTrue(controller.start(session, listOf(binding())))
            pass(aMoment)
            assertIs<SessionError.Storage>(assertIs<SessionState.Error>(controller.state.value).error)
            assertNull(link.config)
        }

    @Test
    fun aFaultOfTheAppIsAnErrorToo() =
        onBed {
            start()
            link.deliver(RawMessage("node-1", "no number".encodeToByteArray(), start))
            pass(aMoment)
            assertIs<SessionError.Internal>(assertIs<SessionState.Error>(controller.state.value).error)
            assertEnded(SessionEnd.ERROR)
        }

    /** REQ-F-191, FDS-4.6. */
    @Test
    fun aSessionOfNodesWithGpsNeedsNoReceiver() =
        onBed {
            start(binding(profile = profile.copy(positionModes = byNode)))
            assertIs<SessionState.Running>(controller.state.value)
            assertEquals(0, source.starts)
            stores.profiles.update(profile.id) { it.copy(deviceIds = it.deviceIds + "node-2") }
            pass(aMoment)
            assertEquals(listOf("node-1", "node-2"), link.config?.topics)
            assertEquals(SourceStatus.Running, source.status.value)
            val found = NodePosition.Found(1.5, 2.5)
            receive(seconds = 0.0, device = "node-2", nodePosition = found)
            pass(aMoment)
            assertEquals(SourceStatus.Stopped, source.status.value)
        }

    /** TC-SE-11; the requests are those of a stub until there are upload workers (WP-2.8). */
    @Test
    fun stopIsAStop() =
        onBed {
            leaveAnInterruptedSession()
            start()
            fix()
            pass(500.milliseconds)
            receive(seconds = 0.4)
            assertEquals(1, stores.measurements.provisional(session.id).size)
            val requests = sendTwo()
            val gate = CompletableDeferred<Unit>()
            memory.beforeWrite = { gate.await() }
            repeat(5) { receive(seconds = 0.41 + it / 100.0) }
            val stopped = clock.time
            coroutineScope {
                launch {
                    delay(1.seconds)
                    memory.beforeWrite = {}
                    gate.complete(Unit)
                }
                controller.stop()
            }
            assertTrue(clock.time - stopped <= 10.seconds, "${clock.time - stopped}")
            assertEnded(SessionEnd.STOP)
            assertEquals(6, stored().size)
            assertEquals(setOf(PositionMethod.NEAREST), stored().map { it.position?.method }.toSet())
            assertEquals(mapOf(OutboxState.DISCARDED to 6L), items())
            val old = SessionId("old")
            val left = mapOf(OutboxState.DONE to 1L, OutboxState.EXPIRED to 1L, OutboxState.WITHHELD to 1L)
            assertEquals(left + (OutboxState.DISCARDED to 19L), items(old))
            assertEquals(listOf("answered", "broken off"), requests)
            assertEquals(SessionState.Idle(StopSummary(session.id, notSent = 25)), controller.state.value)
        }

    private suspend fun SessionBed.leaveAnInterruptedSession() {
        stores.sessions.start(exampleSession("old"))
        val states = List(20) { OutboxState.PENDING } + OutboxState.EXPIRED + OutboxState.WITHHELD
        states.forEachIndexed { i, state ->
            stores.store(exampleMeasurement("old-$i", "old", seconds = -30), exampleItem("old-$i", state = state))
        }
    }

    /** One request is answered after 3 s, the other one never. */
    private suspend fun SessionBed.sendTwo(): List<String> {
        val (first, _) = stores.outbox.nextBatch(TargetId.CUSTOM, 2)
        val ends = mutableListOf<String>()
        uploads.underWay = { limit ->
            coroutineScope {
                launch {
                    delay(3.seconds)
                    stores.outbox.save(first.copy(state = OutboxState.DONE))
                    ends += "answered"
                }
                withTimeoutOrNull(limit) { awaitCancellation() }
                ends += "broken off"
            }
        }
        return ends
    }

    /** What the link has taken in counts, also when the app has not looked at it yet (FDS-2.1). */
    @Test
    fun stopTakesWhatIsStillInTheLink() =
        onBed {
            start()
            fix()
            link.beforeDisconnect = {
                repeat(5) {
                    val uplink = uplink(receptionTime = at(it / 10.0))
                    link.deliver(adapter.message("node-1", ParseResult.Parsed(uplink), clock.now()))
                }
            }
            controller.stop()
            assertEquals(5, stored().size)
        }

    /** What hangs is left behind after its time; a write here takes sixty times as long as on a Raspberry Pi 3B. */
    @Test
    fun stopDoesNotWaitForeverForTheLinkOrTheQueue() =
        onBed {
            start()
            fix()
            link.beforeDisconnect = { awaitCancellation() }
            var writes = 0
            memory.beforeWrite = { if (writes++ > 0) delay(250.milliseconds) }
            repeat(50) { receive(seconds = 0.0) }
            val stopped = clock.time
            controller.stop()
            assertTrue(clock.time - stopped <= 10.seconds, "${clock.time - stopped}")
            assertEquals(SessionEnd.STOP, sessionRow().endedBy)
            assertEquals(emptyList(), stores.measurements.provisional(session.id))
            val counted = diagnostics.counters.value
            assertEquals(50, stored().size + counted.dropped)
            assertEquals(0, counted.queueDepth)
        }

    /** FDS-2.5: the system closes the app. */
    @Test
    fun anInterruptionKeepsTheQueue() =
        onBed {
            start()
            fix()
            receive(seconds = 0.0)
            controller.interrupt()
            assertEnded(SessionEnd.INTERRUPTED)
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
            assertEquals(SessionState.Idle(), controller.state.value)
        }

    /** TC-LB-07. */
    @Test
    fun twoBindingsSideBySide() =
        onBed {
            val links = List(2) { ScriptedLink() }
            val adapters = listOf(ScriptedAdapter(), ScriptedAdapter(NetworkServerType.CHIRPSTACK_V4))
            val targets = listOf(TargetId.TTNMAPPER, TargetId.CUSTOM)
            val bindings =
                List(2) {
                    val own = profile.copy(id = ProfileId("p$it"), type = adapters[it].type)
                    binding("b$it", own, links[it], adapters[it], targets[it])
                }
            start(*bindings.toTypedArray())

            suspend fun send(
                to: Int,
                seconds: Double,
            ) {
                // The same node and counter in both: they are two uplinks all the same
                val uplink = uplink(receptionTime = at(seconds)).copy(time = at(seconds))
                links[to].deliver(adapters[to].message("node-1", ParseResult.Parsed(uplink), clock.now()))
                pass(aMoment)
            }
            fix()
            repeat(6) { send(it % 2, it / 100.0) }
            pass(3.seconds)
            assertEquals(List(6) { "b${it % 2}" }, stored().map { it.bindingId.value })
            assertTrue(stored().take(2).none { MeasurementFlag.DUPLICATE in it.flags })
            stores.targets.save(TargetState(TargetId.TTNMAPPER, pausedSince = start))
            controller.stop(BindingId("b0"))
            assertEquals(LinkState.Disconnected, links[0].state.value)
            assertIs<SessionState.Running>(controller.state.value)
            fix()
            send(1, 3.6)
            pass(3.seconds)
            targets.forEachIndexed { i, target ->
                val ids = stores.outbox.nextBatch(target, 99).map { it.measurementId }
                val own =
                    stores.measurements
                        .measurements(session.id)
                        .toList()
                        .filter { it.bindingId.value == "b$i" }
                assertEquals(own.map { it.id }.toSet(), ids.toSet())
                assertEquals(3 + i, ids.size)
            }
            controller.stop(BindingId("b1"))
            assertEquals(SessionEnd.STOP, sessionRow().endedBy)
        }

    /** Two reasons at the same time: the first counts, and everybody waits for the same end. */
    @Test
    fun aSessionEndsOnce() =
        onBed {
            start()
            coroutineScope {
                val ends = listOf(async { controller.interrupt() }, async { controller.stop() })
                ends.forEach { it.await() }
            }
            assertEquals(SessionEnd.INTERRUPTED, sessionRow().endedBy)
        }
}
