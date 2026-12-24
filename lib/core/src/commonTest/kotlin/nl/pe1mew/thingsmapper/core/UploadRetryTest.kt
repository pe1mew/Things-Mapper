// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** When an item is sent again, and when no more (FDS-10.2). */
class UploadRetryTest {
    private val steps = listOf(5.seconds, 30.seconds, 2.minutes, 10.minutes, 30.minutes, 1.hours, 1.hours)

    private fun List<Pair<String, Duration>>.gaps(id: String = "m0") =
        filter { it.first == id }.map { it.second }.zipWithNext { a, b -> b - a }

    /** Sending goes on for others: after each failure of m0 something else succeeds. */
    private fun UploadBed.failOnly(id: String) {
        onCustom = {
            if (it == id) {
                later { store() }
                uploadAnswer(500)
            } else {
                uploadAnswer(200)
            }
        }
    }

    /** TC-UP-05. */
    @Test
    fun waitsLongerAfterEachFailure(): TestResult =
        onUploads {
            failOnly("m0")
            store()
            pass(23.hours + 59.minutes)
            assertEquals(steps, toCustom.gaps().take(steps.size))
            assertTrue(toCustom.gaps().drop(steps.size).all { it <= 1.hours })
            assertEquals(1, items(TargetId.CUSTOM)[OutboxState.RETRY])
            pass(1.minutes)
            assertEquals(24.hours, toCustom.last { it.first == "m0" }.second)
            assertEquals(1, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
            val attempts = toCustom.size
            pass(24.hours)
            assertEquals(attempts, toCustom.count { it.second <= 24.hours })
            assertEquals(24.hours, toCustom.last { it.first == "m0" }.second)
        }

    /** TC-UP-05: only time in which it could have been sent counts. */
    @Test
    fun noNetworkMakesNothingExpire(): TestResult =
        onUploads {
            failOnly("m0")
            store()
            pass(5.hours)
            network.change(null)
            pass(10.hours)
            network.change(NetworkKind.CELLULAR)
            settle()
            assertEquals(15.hours, toCustom.last { it.first == "m0" }.second)
            pass(3.hours)
            restart()
            pass(16.hours - 1.minutes)
            assertEquals(null, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
            pass(1.hours + 2.minutes)
            assertEquals(1, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
        }

    /** TC-UP-05: the last attempt pauses the target; then that says why, and not the measurement. */
    @Test
    fun aPauseMakesNothingExpire(): TestResult =
        onUploads {
            failOnly("m0")
            store()
            pass(24.hours - 1.seconds)
            onCustom = { uploadAnswer(404) }
            store(2)
            assertEquals(2, custom.state.failuresInARow)
            pass(1.seconds)
            assertEquals(24.hours, toCustom.last { it.first == "m0" }.second)
            assertEquals(PauseReason.ENDPOINT_NOT_FOUND, custom.state.pauseReason)
            assertEquals(null, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
        }

    /** TC-UP-05: a target that held everything back does not make it expire either. */
    @Test
    fun timeOfAHeldTargetDoesNotCount(): TestResult =
        onUploads {
            val noAnswer = HttpAnswer.NoAnswer("ConnectException")
            onCustom = { if (it == "m2") uploadAnswer(200) else noAnswer }
            store(2)
            pass(1.hours)
            onCustom = { noAnswer }
            store(3)
            pass(20.hours)
            failOnly("m1")
            pass(8.hours)
            val waiting = items(TargetId.CUSTOM)
            assertEquals(1, waiting[OutboxState.RETRY], "$waiting")
            assertEquals(null, waiting[OutboxState.EXPIRED])
            pass(18.hours)
            assertEquals(1, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
        }

    /** TC-UP-06. */
    @Test
    fun aRefusedMeasurementIsNotSentAgain(): TestResult =
        onUploads {
            onTtnMapper = { uploadAnswer(200, """{"success":false,"message":"rate limited"}""") }
            onCustom = { uploadAnswer(400) }
            store()
            pass(48.hours)
            assertEquals(1, toTtnMapper.size)
            assertEquals(1, toCustom.size)
            assertEquals(mapOf(OutboxState.REJECTED to 1), items(TargetId.TTNMAPPER))
            assertEquals(mapOf(OutboxState.REJECTED to 1), items(TargetId.CUSTOM))
            assertTrue(log().any { "rate limited" in it && "HTTP 200" in it }, "${log()}")
        }

    /** TC-UP-06: it holds for the target, not for the item alone. */
    @Test
    fun theServerMayAskToWait(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(429).copy(retryAfterSeconds = 600) }
            store()
            pass(1.minutes)
            onCustom = { uploadAnswer(200) }
            store()
            pass(9.minutes - 1.seconds)
            assertEquals(1, toCustom.size)
            pass(1.seconds)
            assertEquals(listOf(Duration.ZERO, 10.minutes, 10.minutes), toCustom.map { it.second })
            assertEquals(listOf("m0", "m0", "m1"), toCustom.map { it.first })
        }

    /** A server must not be able to stop the uploads for good. */
    @Test
    fun aServerCannotAskForMoreThanADay(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(503).copy(retryAfterSeconds = Long.MAX_VALUE) }
            store()
            pass(25.hours)
            assertEquals(listOf(Duration.ZERO, 24.hours), toCustom.map { it.second })
        }

    /** Two failures are too few to pause a target, however long the server asked to wait between them. */
    @Test
    fun aLongWaitIsNoPause(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(503).copy(retryAfterSeconds = 25.hours.inWholeSeconds) }
            store()
            pass(24.hours + 1.minutes)
            assertEquals(2, toCustom.size)
            assertEquals(null, custom.state.pausedSince)
        }

    /** TC-UP-24: the first answer after a silence releases also what had failed on its own before. */
    @Test
    fun theFirstAnswerReleasesWhatWaitsLong(): TestResult =
        onUploads {
            failOnly("m0")
            store()
            pass(1.hours)
            onCustom = { HttpAnswer.NoAnswer("ConnectException") }
            store(3)
            assertEquals(3, custom.state.silentInARow)
            onCustom = { uploadAnswer(200) }
            pass(1.minutes)
            assertEquals(setOf(OutboxState.DONE), items(TargetId.CUSTOM).keys)
        }

    /** TC-UP-10 in virtual time. */
    @Test
    fun theReturnOfTheNetworkIsUsedAtOnce(): TestResult =
        onUploads {
            network.change(null)
            store(3)
            pass(2.hours)
            assertEquals(emptyList(), toCustom)
            assertEquals(UploadActivity.WAITING_FOR_NETWORK, custom.activity)
            network.change(NetworkKind.CELLULAR)
            settle()
            assertEquals(listOf(2.hours, 2.hours, 2.hours), toCustom.map { it.second })
            assertEquals(UploadActivity.IDLE, custom.activity)
        }

    /** Also to a target that did not answer before. */
    @Test
    fun theReturnOfTheNetworkIsUsedForAHeldTargetToo(): TestResult =
        onUploads {
            onCustom = { HttpAnswer.NoAnswer("ConnectException") }
            store(3)
            pass(3.hours)
            network.change(null)
            pass(1.minutes)
            val before = toCustom.size
            network.change(NetworkKind.CELLULAR)
            settle()
            assertEquals(before + 1, toCustom.size)
            assertEquals("m0", toCustom.last().first, "the oldest one, though its next attempt was later")
        }

    /** A dead spot says nothing about the server, and does not make the wait longer. */
    @Test
    fun aFailureWithoutNetworkDoesNotCount(): TestResult =
        onUploads {
            onCustom = {
                network.change(null)
                HttpAnswer.NoAnswer("ConnectException")
            }
            repeat(4) {
                store()
                network.change(NetworkKind.CELLULAR)
                settle()
            }
            assertEquals(0, custom.state.silentInARow)
            onCustom = { uploadAnswer(200) }
            network.change(NetworkKind.WIFI)
            settle()
            assertEquals(mapOf(OutboxState.DONE to 4), items(TargetId.CUSTOM))
        }

    /** The device had a wrong date when it wrote the time of the next attempt. */
    @Test
    fun aClockThatIsPutBackDelaysNothingForLong(): TestResult =
        onUploads {
            clock.offset = 1000.hours
            onCustom = { uploadAnswer(500) }
            store()
            clock.offset = Duration.ZERO
            onCustom = { uploadAnswer(200) }
            restart()
            pass(1.hours)
            assertEquals(mapOf(OutboxState.DONE to 1), items(TargetId.CUSTOM))
            // While the app runs
            clock.offset = 1000.hours
            onCustom = { uploadAnswer(500) }
            store()
            clock.offset = Duration.ZERO
            onCustom = { uploadAnswer(200) }
            pass(10.seconds)
            assertEquals(mapOf(OutboxState.DONE to 2), items(TargetId.CUSTOM))
        }

    /** TC-UP-06: a fault in the app itself must not block those behind it. */
    @Test
    fun whatCannotBeBuiltIsRejected(): TestResult =
        onUploads {
            ports = listOf(BrokenTarget("m0"))
            restart()
            store(2)
            assertEquals(listOf("m1"), toCustom.map { it.first })
            assertEquals(mapOf(OutboxState.REJECTED to 1, OutboxState.DONE to 1), items(TargetId.CUSTOM))
        }

    private class BrokenTarget(
        private val broken: String,
        private val good: UploadTargetPort = FakeTarget(TargetId.CUSTOM),
    ) : UploadTargetPort by good {
        override fun build(
            measurement: Measurement,
            session: Session,
            config: TargetConfig,
        ): HttpRequest {
            check(measurement.id.value != broken) { "secret" }
            return good.build(measurement, session, config)
        }
    }
}
