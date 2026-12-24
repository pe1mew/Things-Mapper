// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.DiscardScope
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.WithheldReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

public abstract class OutboxStoreContract : StorageContract() {
    private val withheld = CheckResult.Withheld(4, WithheldReason.ACCURACY, "12.5; m")

    @Test
    public fun itemsAreTakenOldestFirstAndOnlyOnce(): TestResult =
        test {
            sessions.start(exampleSession())
            listOf("a" to 3, "c" to 1, "b" to 2).forEach { (id, seconds) ->
                store(exampleMeasurement(id, seconds = seconds), exampleItem(id))
            }
            assertEquals(listOf("c", "b"), take(2))
            assertEquals(listOf("a"), take(2))
            assertEquals(emptyList(), take(2))
        }

    @Test
    public fun anItemWaitsForItsTimeAndItsTarget(): TestResult =
        test {
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem(nextAttemptAt = exampleTime(10)))
            assertEquals(emptyList(), take(9))
            clock.time = exampleTime(10)
            assertEquals(emptyList(), outbox.nextBatch(TargetId.TTNMAPPER, 9))
            assertEquals(listOf("m-1"), take(9))
        }

    @Test
    public fun onlyWaitingItemsAreTaken(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(setOf("PENDING", "RETRY"), take(99).toSet())
        }

    @Test
    public fun anItemIsStoredAfterItsAnswer(): TestResult =
        test {
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem().copy(checkResult = withheld))
            val taken = outbox.nextBatch(TargetId.CUSTOM, 1).single()
            assertEquals(exampleItem(state = OutboxState.IN_FLIGHT).copy(checkResult = withheld), taken)
            val answered =
                taken.copy(
                    state = OutboxState.RETRY,
                    attempts = 3,
                    sendableMs = 1234,
                    nextAttemptAt = exampleTime(-1),
                    lastError = "timeout",
                    lastResponse = "HTTP 503",
                )
            // The verdict of the upload check stays as it was written
            outbox.save(answered.copy(checkResult = null))
            assertEquals(listOf(answered.copy(state = OutboxState.IN_FLIGHT)), outbox.nextBatch(TargetId.CUSTOM, 1))
        }

    @Test
    public fun stopGivesUpAllThatWaits(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(3, outbox.discard(DiscardScope.Everything))
            assertStates(OutboxState.DISCARDED, "PENDING", "RETRY", "IN_FLIGHT")
        }

    /** The summary counts points, not requests. */
    @Test
    public fun aMeasurementForTwoTargetsCountsOnce(): TestResult =
        test {
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem(), exampleItem(target = TargetId.TTNMAPPER))
            assertEquals(1, outbox.discard(DiscardScope.Everything))
            assertEquals(emptyList(), take(9) + outbox.nextBatch(TargetId.TTNMAPPER, 9))
        }

    @Test
    public fun aSwitchGivesUpWhatIsNotDone(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(0, outbox.discard(DiscardScope.Switch(TargetId.TTNMAPPER)))
            assertEquals(0, outbox.discard(DiscardScope.Switch(TargetId.CUSTOM, ProfileId("another"))))
            assertStates()
            assertEquals(4, outbox.discard(DiscardScope.Switch(TargetId.CUSTOM, ProfileId("profile-1"))))
            assertStates(OutboxState.DISCARDED, "PENDING", "RETRY", "EXPIRED", "REJECTED")
        }

    @Test
    public fun uploadAgainTakesWhatWasNotDelivered(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(0, outbox.release(SessionId("session-1"), setOf(TargetId.TTNMAPPER)))
            assertEquals(0, outbox.release(SessionId("another"), setOf(TargetId.CUSTOM)))
            assertEquals(3, outbox.release(SessionId("session-1"), TargetId.entries.toSet()))
            assertStates(OutboxState.PENDING, "DISCARDED", "EXPIRED", "REJECTED")
            val released = outbox.nextBatch(TargetId.CUSTOM, 99).filter { it.measurementId.value == "EXPIRED" }
            assertEquals(listOf(0 to 0L), released.map { it.attempts to it.sendableMs })
        }

    /** Also what was given up: *Upload again* would send it after all. */
    @Test
    public fun whatFailedTheCheckIsWithheldAgain(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(0, outbox.withhold(TargetId.CUSTOM))
            storeOneOfEveryState(prefix = "failed-", checkResult = withheld)
            assertEquals(5, outbox.withhold(TargetId.CUSTOM))
            val changed = listOf("PENDING", "RETRY", "EXPIRED", "DISCARDED", "REJECTED")
            assertStates(OutboxState.WITHHELD, *changed.map { "failed-$it" }.toTypedArray())
        }

    @Test
    public fun afterACrashWhatWasUnderWayIsSentAgain(): TestResult =
        test {
            storeOneOfEveryState()
            assertEquals(0, outbox.recover(setOf(TargetId.CUSTOM)))
            assertStates(OutboxState.PENDING, "IN_FLIGHT")
        }

    @Test
    public fun aWrongClockDelaysAnItemByAnHourAtMost(): TestResult =
        test {
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem(nextAttemptAt = clock.time + 9000.hours))
            store(exampleMeasurement("m-2"), exampleItem("m-2", nextAttemptAt = clock.time + 1.hours))
            outbox.recover(setOf(TargetId.CUSTOM))
            clock.time += 1.hours
            assertEquals(listOf("m-1", "m-2"), take(9))
        }

    @Test
    public fun itemsOfAMissingTargetAreGivenUp(): TestResult =
        test {
            storeOneOfEveryState()
            // The one that was under way waits again first
            assertEquals(4, outbox.recover(setOf(TargetId.TTNMAPPER)))
            assertStates(OutboxState.DISCARDED, "PENDING", "RETRY", "EXPIRED", "IN_FLIGHT")
            assertEquals(0, outbox.recover(emptySet()))
        }

    @Test
    public fun theStateOfATargetIsKept(): TestResult =
        test {
            assertEquals(TargetState(TargetId.CUSTOM), outbox.state(TargetId.CUSTOM))
            val paused =
                TargetState(
                    TargetId.CUSTOM,
                    failuresInARow = 3,
                    silentMs = 99,
                    pausedSince = exampleTime(1),
                    pauseReason = PauseReason.ACCESS_REFUSED,
                    lastStatus = "HTTP 403",
                    lastAttemptAt = exampleTime(2),
                    nextProbeAt = exampleTime(3),
                )
            outbox.save(paused.copy(failuresInARow = 1))
            outbox.save(paused)
            assertEquals(paused, outbox.state(TargetId.CUSTOM))
            assertEquals(TargetState(TargetId.TTNMAPPER), outbox.state(TargetId.TTNMAPPER))
        }

    private suspend fun Storage.take(limit: Int) =
        outbox.nextBatch(TargetId.CUSTOM, limit).map { it.measurementId.value }

    private val stored = mutableMapOf<String, OutboxState>()

    /** A measurement for every state, with the state as its id. */
    private suspend fun Storage.storeOneOfEveryState(
        prefix: String = "",
        checkResult: CheckResult.Withheld? = null,
    ) {
        if (stored.isEmpty()) sessions.start(exampleSession())
        OutboxState.entries.forEach { state ->
            val id = prefix + state.name
            val item = exampleItem(id, state = state).copy(attempts = 5, sendableMs = 9, checkResult = checkResult)
            store(exampleMeasurement(id), item)
            stored[id] = state
        }
    }

    /** As stored, except that the items [ids] are now [state]. */
    private suspend fun Storage.assertStates(
        state: OutboxState = OutboxState.PENDING,
        vararg ids: String,
    ) {
        assertEquals(ids.size, ids.count { it in stored })
        val expected = stored.entries.groupingBy { if (it.key in ids) state else it.value }.eachCount()
        val summary = checkNotNull(sessions.summary(SessionId("session-1")).first())
        assertEquals(expected.mapValues { it.value.toLong() }, summary.uploads.getValue(TargetId.CUSTOM))
    }
}
