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
import nl.pe1mew.thingsmapper.core.Waiting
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
            val scope = DiscardScope.Switch(TargetId.CUSTOM, ProfileId("profile-1"))
            assertEquals(4, outbox.wouldDiscard(scope))
            assertEquals(4, outbox.wouldDiscard(DiscardScope.Switch(TargetId.CUSTOM)))
            assertStates()
            assertEquals(4, outbox.discard(scope))
            assertStates(OutboxState.DISCARDED, "PENDING", "RETRY", "EXPIRED", "REJECTED")
            assertEquals(0, outbox.wouldDiscard(scope))
        }

    /** The format of an endpoint may be one that carries the uplinks of The Things Stack only. */
    @Test
    public fun aNewFormatGivesUpWhatItCannotCarry(): TestResult =
        test {
            sessions.start(exampleSession())
            listOf(
                "tts" to "NS_TTS_V3://ttn@000013",
                "small" to "ns_tts_v3://x",
                "chirp" to "NS_CHIRP://x",
                "none" to null,
            ).forEach { (id, network) -> store(exampleMeasurement(id).copy(networkId = network), exampleItem(id)) }
            store(exampleMeasurement("done").copy(networkId = null), exampleItem("done", state = OutboxState.DONE))
            val scope = DiscardScope.OtherNetworks(TargetId.CUSTOM, "NS_TTS_V3://")
            assertEquals(0, outbox.discard(scope.copy(target = TargetId.TTNMAPPER)))
            assertEquals(3, outbox.wouldDiscard(scope))
            assertEquals(3, outbox.discard(scope))
            assertEquals(listOf("tts"), take(9))
        }

    @Test
    public fun whatWaitsIsCountedWithItsNextAttempt(): TestResult =
        test {
            sessions.start(exampleSession())
            assertEquals(Waiting(0, null), outbox.waiting(TargetId.CUSTOM))
            store(exampleMeasurement("a"), exampleItem("a", nextAttemptAt = exampleTime(9), state = OutboxState.RETRY))
            store(exampleMeasurement("b"), exampleItem("b", nextAttemptAt = exampleTime(7)))
            store(
                exampleMeasurement("c"),
                exampleItem("c", nextAttemptAt = exampleTime(1), state = OutboxState.IN_FLIGHT),
            )
            store(exampleMeasurement("d"), exampleItem("d", state = OutboxState.EXPIRED))
            assertEquals(Waiting(3, exampleTime(7)), outbox.waiting(TargetId.CUSTOM))
            assertEquals(Waiting(0, null), outbox.waiting(TargetId.TTNMAPPER))
        }

    @Test
    public fun whatWaitsIsDueAtOnceWhenTheNetworkIsBack(): TestResult =
        test {
            sessions.start(exampleSession())
            store(
                exampleMeasurement("a"),
                exampleItem("a", nextAttemptAt = clock.time + 1.hours, state = OutboxState.RETRY),
            )
            store(
                exampleMeasurement("b"),
                exampleItem("b", nextAttemptAt = clock.time + 1.hours, state = OutboxState.EXPIRED),
            )
            outbox.hasten(TargetId.TTNMAPPER)
            assertEquals(emptyList(), take(9))
            outbox.hasten(TargetId.CUSTOM)
            assertEquals(listOf("a"), take(9))
        }

    @Test
    public fun retryNowTakesWhatExpiredOrWasRejectedInThisSession(): TestResult =
        test {
            storeOneOfEveryState()
            val states = setOf(OutboxState.EXPIRED, OutboxState.REJECTED)
            assertEquals(0, outbox.release(SessionId("session-1"), setOf(TargetId.TTNMAPPER), states))
            assertEquals(0, outbox.release(SessionId("another"), setOf(TargetId.CUSTOM), states))
            assertStates()
            assertEquals(2, outbox.release(SessionId("session-1"), setOf(TargetId.CUSTOM), states))
            assertStates(OutboxState.PENDING, "EXPIRED", "REJECTED")
            assertEquals(
                0,
                outbox.nextBatch(TargetId.CUSTOM, 99).single { it.measurementId.value == "EXPIRED" }.attempts,
            )
        }

    @Test
    public fun anItemOfADeletedMeasurementStaysAway(): TestResult =
        test {
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem())
            val taken = outbox.nextBatch(TargetId.CUSTOM, 1).single()
            sessions.delete(setOf(SessionId("session-1")))
            outbox.save(taken.copy(state = OutboxState.RETRY))
            assertEquals(Waiting(0, null), outbox.waiting(TargetId.CUSTOM))
        }

    @Test
    public fun uploadAgainTakesWhatWasNotDelivered(): TestResult =
        test {
            storeOneOfEveryState()
            val again = setOf(OutboxState.DISCARDED, OutboxState.EXPIRED, OutboxState.REJECTED)
            assertEquals(0, outbox.release(SessionId("session-1"), setOf(TargetId.TTNMAPPER), again))
            assertEquals(0, outbox.release(SessionId("another"), setOf(TargetId.CUSTOM), again))
            assertEquals(3, outbox.release(SessionId("session-1"), TargetId.entries.toSet(), again))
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
            assertEquals(TargetState(TargetId.CUSTOM), targets.state(TargetId.CUSTOM))
            val paused =
                TargetState(
                    TargetId.CUSTOM,
                    failuresInARow = 3,
                    silentInARow = 2,
                    silentMs = 99,
                    pausedSince = exampleTime(1),
                    pauseReason = PauseReason.ACCESS_REFUSED,
                    lastStatus = "HTTP 403",
                    lastAttemptAt = exampleTime(2),
                    nextProbeAt = exampleTime(3),
                )
            targets.save(paused.copy(failuresInARow = 1))
            targets.save(paused)
            assertEquals(paused, targets.state(TargetId.CUSTOM))
            assertEquals(TargetState(TargetId.TTNMAPPER), targets.state(TargetId.TTNMAPPER))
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
