// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class UploadWorkersTest {
    /** TC-UP-07. */
    @Test
    fun atMostTwoAtOnceToATarget(): TestResult =
        onUploads {
            settings.set(UploadSettings.consent, false)
            onCustom = {
                delay(3.seconds)
                uploadAnswer(200)
            }
            store(50)
            assertEquals(2, http.underWay)
            pass(75.seconds)
            assertEquals(2, http.mostAtOnce)
            assertEquals(List(50) { "m$it" }, toCustom.map { it.first })
            assertEquals(mapOf(OutboxState.DONE to 50), items(TargetId.CUSTOM))
        }

    /** TC-SE-11: one answer comes in time, the other request is broken off, and then it is quiet. */
    @Test
    fun aStopWaitsForAnAnswerButNotForever(): TestResult =
        onUploads {
            settings.set(UploadSettings.consent, false)
            onCustom = {
                delay(if (it == "m0") 3.seconds else 1.hours)
                uploadAnswer(200)
            }
            store(20)
            var duration = Duration.INFINITE
            later {
                val from = time
                workers.pause(10.seconds) {
                    duration = time - from
                    assertEquals(0, http.underWay)
                    memory.outbox.discard(DiscardScope.Everything)
                }
            }
            pass(3.hours)
            assertEquals(10.seconds, duration)
            assertEquals(1, http.releases)
            assertEquals(2, toCustom.size)
            assertEquals(mapOf(OutboxState.DONE to 1, OutboxState.DISCARDED to 19), items(TargetId.CUSTOM))
        }

    @Test
    fun aStopDoesNotWaitWithoutNeed(): TestResult =
        onUploads {
            onCustom = {
                delay(2.seconds)
                uploadAnswer(200)
            }
            store(5)
            val from = time
            workers.pause(10.seconds) { assertEquals(2.seconds, time - from) }
            pass(10.seconds)
            assertEquals(mapOf(OutboxState.DONE to 5), items(TargetId.CUSTOM))
        }

    /** The item that was broken off waits as before; whether the server had it is not known. */
    @Test
    fun whatWasBrokenOffIsSentAgain(): TestResult =
        onUploads {
            onCustom = { never() }
            store()
            workers.pause(1.seconds) { assertEquals(mapOf(OutboxState.PENDING to 1), items(TargetId.CUSTOM)) }
            assertEquals(0, custom.state.silentInARow)
            onCustom = { uploadAnswer(200) }
            workers.pause(1.seconds) { }
            settle()
            assertEquals(2, toCustom.size)
        }

    /** FDS-2.5: the queue survives the end of the app. */
    @Test
    fun aRestartSendsWhatWasUnderWay(): TestResult =
        onUploads {
            onCustom = { never() }
            store(3)
            onCustom = { uploadAnswer(200) }
            restart()
            assertEquals(mapOf(OutboxState.DONE to 3), items(TargetId.CUSTOM))
            assertEquals(5, toCustom.size)
        }

    /** The database refuses for a while; the answer is not lost and nothing is sent twice. */
    @Test
    fun anAnswerSurvivesAFaultOfTheDatabase(): TestResult =
        onUploads {
            settings.set(UploadSettings.consent, false)
            val fault = FaultyOutbox(memory.outbox, memory.targets)
            outbox = fault
            targets = fault
            restart()
            onCustom = {
                fault.isBroken = true
                uploadAnswer(200)
            }
            store(3)
            pass(10.minutes)
            assertEquals(2, toCustom.size)
            fault.isBroken = false
            onCustom = { uploadAnswer(200) }
            pass(2.minutes)
            assertEquals(listOf("m0", "m1", "m2"), toCustom.map { it.first })
            assertEquals(mapOf(OutboxState.DONE to 3), items(TargetId.CUSTOM))
        }

    @Test
    fun aFaultAtTheStartOnlyDelays(): TestResult =
        onUploads {
            val fault = FaultyOutbox(memory.outbox, memory.targets).apply { isBroken = true }
            outbox = fault
            targets = fault
            restart()
            store()
            pass(5.minutes)
            assertEquals(0, toCustom.size)
            fault.isBroken = false
            pass(2.minutes)
            assertEquals(1, toCustom.size)
        }

    /** TC-UP-28 in virtual time. */
    @Test
    fun wiFiOnlyWaitsForWiFiOrACable(): TestResult =
        onUploads {
            choices.make(UploadChange.WifiOnly(true))
            network.change(NetworkKind.CELLULAR)
            store(2)
            pass(25.hours)
            assertEquals(0, http.requests.size)
            assertEquals(UploadActivity.WAITING_FOR_WIFI, custom.activity)
            network.change(NetworkKind.OTHER)
            pass(1.hours)
            assertEquals(0, http.requests.size)
            network.change(NetworkKind.WIRED)
            settle()
            assertEquals(4, http.requests.size)
            network.change(NetworkKind.CELLULAR)
            store()
            assertEquals(4, http.requests.size)
            choices.make(UploadChange.WifiOnly(false))
            settle()
            assertEquals(6, http.requests.size)
            assertEquals(null, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
        }

    /** REQ-NF-007: a worker with nothing to do does nothing, not even look at the clock. */
    @Test
    fun anEmptyQueueCausesNoWork(): TestResult =
        onUploads {
            val counting = FaultyOutbox(memory.outbox, memory.targets)
            outbox = counting
            targets = counting
            restart()
            store()
            val calls = counting.calls
            pass(48.hours)
            assertEquals(calls, counting.calls)
            assertEquals(UploadActivity.IDLE, custom.activity)
        }

    @Test
    fun theStatusSaysWhatHappens(): TestResult =
        onUploads {
            assertEquals(UploadActivity.IDLE, custom.activity)
            val answer = CompletableDeferred<HttpAnswer>()
            onCustom = { answer.await() }
            store(3)
            assertEquals(UploadActivity.SENDING to 3, custom.activity to custom.waiting)
            answer.complete(uploadAnswer(500))
            settle()
            assertEquals(UploadActivity.RETRYING to 3, custom.activity to custom.waiting)
            assertEquals(5.seconds, custom.nextAttemptAt?.minus(clock.now()))
            choices.make(UploadChange.CustomEndpointOn(false))
            settle()
            assertEquals(UploadActivity.OFF to 0, custom.activity to custom.waiting)
        }

    /** A session that was recorded by another installation is not this user's to send. */
    @Test
    fun anImportedSessionIsNeverSent(): TestResult =
        onUploads {
            val imported = exampleSession("imported").copy(imported = true)
            memory.sessions.start(imported)
            store(session = imported)
            assertEquals(0, http.requests.size)
            assertTrue(items(TargetId.CUSTOM, imported.id).isEmpty())
        }

    /** Before [UploadWorkers.start], as when a session is recovered, *Stop* waits for nothing. */
    @Test
    fun beforeTheStartAPauseIsOnlyItsBlock(): TestResult =
        onUploads {
            val idle = otherWorkers()
            assertEquals(7, idle.pause(10.seconds) { 7 })
            idle.retryNow(TargetId.CUSTOM)
        }

    /** Both stores of the uploads, on a database that may refuse. */
    private class FaultyOutbox(
        private val good: OutboxStore,
        private val goodStates: TargetStateStore,
    ) : OutboxStore by good,
        TargetStateStore {
        var isBroken = false
        var calls = 0

        private fun check() {
            calls++
            check(!isBroken) { "disk full" }
        }

        override suspend fun state(target: TargetId) = check().let { goodStates.state(target) }

        override suspend fun waiting(target: TargetId) = check().let { good.waiting(target) }

        override suspend fun nextBatch(
            target: TargetId,
            limit: Int,
        ) = check().let { good.nextBatch(target, limit) }

        override suspend fun save(item: OutboxItem) = check().let { good.save(item) }

        override suspend fun save(state: TargetState) = check().let { goodStates.save(state) }
    }
}
