// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A target that does not take uploads (FDS-10.2). */
class UploadPauseTest {
    private val page = uploadAnswer(200, "<html>", "text/html; charset=utf-8")
    private val redirect = uploadAnswer(302).copy(redirectTo = "https://login.test")

    /** TC-UP-17, TC-UP-20, TC-UP-21. */
    @Test
    fun threeRefusalsInARowPauseTheTarget(): TestResult =
        onUploads {
            val answers = listOf(404, 405, 410, 401, 403).map { uploadAnswer(it) } + page + redirect
            val reasons =
                List(3) { PauseReason.ENDPOINT_NOT_FOUND } + List(2) { PauseReason.ACCESS_REFUSED } +
                    List(2) { PauseReason.UNEXPECTED_ANSWER }
            answers.zip(reasons).forEach { (answer, reason) ->
                toCustom.clear()
                onCustom = { answer }
                store(5)
                pass(23.hours)
                assertEquals(3, toCustom.size, "$answer")
                assertEquals(reason, custom.state.pauseReason)
                assertEquals(UploadActivity.PAUSED, custom.activity)
                assertEquals(null, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
                assertEquals(null, items(TargetId.CUSTOM)[OutboxState.REJECTED])
                onCustom = { uploadAnswer(200) }
                workers.retryNow(TargetId.CUSTOM)
                settle()
                assertEquals(setOf(OutboxState.DONE), items(TargetId.CUSTOM).keys)
                assertEquals(null, custom.state.pausedSince)
            }
            // The other one never stopped
            assertEquals(35, toTtnMapper.size)
            assertEquals(answers.size, log().count { "Paused: CUSTOM" in it })
            assertTrue(log().any { "UNEXPECTED_ANSWER, HTTP 302" in it && "to https://login.test" in it }, "${log()}")
            assertTrue(log().any { "text/html" in it })
        }

    /** The reason is that of the last answer. */
    @Test
    fun aMixPausesItToo(): TestResult =
        onUploads {
            val answers = ArrayDeque(listOf(uploadAnswer(403), uploadAnswer(404), page))
            onCustom = { answers.removeFirst() }
            store()
            pass(1.hours)
            assertEquals(PauseReason.UNEXPECTED_ANSWER, custom.state.pauseReason)
            assertEquals(emptyList(), answers.toList())
        }

    @Test
    fun anotherAnswerStartsTheCountAgain(): TestResult =
        onUploads {
            var number = 0
            onCustom = { if (++number % 3 == 0) uploadAnswer(200) else uploadAnswer(404) }
            repeat(5) {
                store()
                pass(3.hours)
            }
            assertEquals(null, custom.state.pausedSince)
            assertEquals(mapOf(OutboxState.DONE to 5), items(TargetId.CUSTOM))
        }

    /** A server that does not answer says nothing about the endpoint. */
    @Test
    fun noAnswerDoesNotStartTheCountAgain(): TestResult =
        onUploads {
            val answers = ArrayDeque(listOf(404, 503, 404, 503, 404).map { uploadAnswer(it) })
            onCustom = { answers.removeFirst() }
            store()
            pass(1.hours)
            assertEquals(PauseReason.ENDPOINT_NOT_FOUND, custom.state.pauseReason)
        }

    /** TC-UP-17. */
    @Test
    fun aPausedTargetIsTriedOnceADay(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(404) }
            store(10)
            pass(1.minutes)
            assertEquals(3, toCustom.size)
            restart()
            pass(24.hours - 2.minutes)
            assertEquals(3, toCustom.size)
            pass(1.minutes)
            assertEquals(4, toCustom.size)
            // No answer does not end the pause, and the next try is a day later
            onCustom = { HttpAnswer.NoAnswer("SocketTimeoutException") }
            pass(24.hours)
            assertEquals(5, toCustom.size)
            pass(24.hours - 1.minutes)
            assertEquals(5, toCustom.size)
            assertEquals(1, log().count { "Paused: CUSTOM" in it })
            onCustom = { uploadAnswer(200) }
            toCustom.clear()
            pass(1.minutes)
            assertEquals(List(10) { "m$it" }, toCustom.map { it.first })
            assertEquals(1, log().count { "Goes on: CUSTOM" in it })
            assertEquals(null, custom.state.pausedSince)
        }

    /** TC-UP-17: also when that is within a day of the last try, but only the first item. */
    @Test
    fun theFirstItemOfASessionTriesIt(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(404) }
            store(4)
            pass(1.hours)
            assertEquals(3, toCustom.size)
            workers.sessionStarted()
            settle()
            assertEquals(3, toCustom.size)
            store()
            assertEquals(4, toCustom.size)
            store()
            pass(23.hours)
            assertEquals(4, toCustom.size)
            pass(1.hours)
            assertEquals(5, toCustom.size)
        }

    /** The probe of a session is not saved up for a pause that comes later. */
    @Test
    fun aSessionOnAHealthyTargetHasNoProbe(): TestResult =
        onUploads {
            workers.sessionStarted()
            store()
            onCustom = { uploadAnswer(404) }
            store(4)
            pass(23.hours)
            assertEquals(1 + 3, toCustom.size)
        }

    /** TC-UP-24. */
    @Test
    fun aTargetThatDoesNotAnswerIsPausedAfterADay(): TestResult =
        onUploads {
            onCustom = { HttpAnswer.NoAnswer("ConnectException") }
            store(100)
            pass(1.seconds)
            assertEquals(listOf("m0", "m1", "m2"), toCustom.map { it.first })
            pass(12.hours)
            assertTrue(toCustom.size in 14..20, "${toCustom.size}")
            assertEquals(
                setOf("m0"),
                toCustom
                    .drop(3)
                    .map { it.first }
                    .toSet(),
            )
            assertEquals(null, custom.state.pausedSince)
            network.change(null)
            pass(6.hours)
            network.change(NetworkKind.CELLULAR)
            pass(11.hours + 58.minutes)
            assertEquals(null, custom.state.pausedSince)
            pass(3.minutes)
            assertEquals(PauseReason.NO_ANSWER, custom.state.pauseReason)
            assertEquals(null, items(TargetId.CUSTOM)[OutboxState.EXPIRED])
            assertTrue(toCustom.size < 40, "${toCustom.size}")
            val paused = toCustom.size
            pass(23.hours + 50.minutes)
            assertEquals(paused, toCustom.size)
            pass(24.hours)
            assertEquals(paused + 1, toCustom.size)
            toCustom.clear()
            onCustom = { uploadAnswer(200) }
            pass(24.hours)
            assertEquals(List(100) { "m$it" }, toCustom.map { it.first })
            assertEquals(1, log().count { "Paused: CUSTOM" in it })
        }

    /** TC-UP-24: a service that comes back within the day gets the queue at its first answer. */
    @Test
    fun theFirstAnswerReleasesTheQueue(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(503) }
            store(20)
            pass(3.hours)
            assertEquals(UploadActivity.RETRYING, custom.activity)
            toCustom.clear()
            onCustom = { uploadAnswer(200) }
            pass(1.hours)
            assertEquals(List(20) { "m$it" }, toCustom.map { it.first })
            assertEquals(1, toCustom.map { it.second }.toSet().size)
        }

    /** A refusal is an answer: the silence starts again after it, and the refusals go on counting. */
    @Test
    fun aRefusalEndsTheSilence(): TestResult =
        onUploads {
            val silence = HttpAnswer.NoAnswer("ConnectException")
            val answers = mutableListOf(silence, silence, uploadAnswer(404), silence)
            onCustom = { answers.removeAt(0) }
            store()
            pass(3.minutes)
            assertEquals(4, toCustom.size)
            assertEquals(1, custom.state.silentInARow)
            assertEquals(1, custom.state.failuresInARow)
        }

    /** The day of silence goes on after a restart. */
    @Test
    fun aRestartDoesNotStartTheDayAgain(): TestResult =
        onUploads {
            onCustom = { HttpAnswer.NoAnswer("ConnectException") }
            store(3)
            repeat(5) {
                pass(5.hours)
                restart()
            }
            pass(3.hours)
            assertEquals(PauseReason.NO_ANSWER, custom.state.pauseReason)
        }

    /** *Edit endpoint*: a new address deserves a new try. */
    @Test
    fun aNewAddressIsUsedAtOnce(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(401) }
            store(3)
            pass(1.hours)
            assertEquals(PauseReason.ACCESS_REFUSED, custom.state.pauseReason)
            onCustom = { uploadAnswer(200) }
            endpoint.save(EndpointInput(Secret("https://example.test/new")))
            workers.retryNow(TargetId.CUSTOM)
            settle()
            assertEquals(mapOf(OutboxState.DONE to 3), items(TargetId.CUSTOM))
            assertEquals(
                "https://example.test/new",
                http.requests
                    .last()
                    .url
                    .reveal(),
            )
        }

    /** The time of the next try was written while the date of the device was wrong. */
    @Test
    fun aWrongDateDoesNotPauseItForYears(): TestResult =
        onUploads {
            clock.offset = 10_000.hours
            onCustom = { uploadAnswer(404) }
            store()
            pass(1.hours)
            clock.offset = 0.hours
            restart()
            onCustom = { uploadAnswer(200) }
            pass(25.hours)
            assertEquals(mapOf(OutboxState.DONE to 1), items(TargetId.CUSTOM))
        }
}
