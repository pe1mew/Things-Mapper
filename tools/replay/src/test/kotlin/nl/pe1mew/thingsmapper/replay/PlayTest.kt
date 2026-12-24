// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.testing.RecordedMessage
import nl.pe1mew.thingsmapper.testing.VirtualClock
import nl.pe1mew.thingsmapper.testing.exampleTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PlayTest {
    private val done = mutableListOf<Pair<Long, String>>()

    private fun TestScope.note(text: String) {
        done += currentTime to text
    }

    @Test
    fun messagesAndTrackKeepInStep() =
        runTest {
            val old = 100.days
            val recording = listOf(4, 1).map { RecordedMessage(exampleTime(it) + -old, "app/$it", ByteArray(0)) }
            val track =
                listOf(0, 1, 2).map { i ->
                    Sentences(
                        exampleTime(i) + -old,
                    ) { shown -> listOf("${(shown - exampleTime(0)).inWholeMilliseconds}") }
                }
            val steps =
                messageSteps(recording, Rewrite("app/", "test/")) { topic, _ -> note(topic) } +
                    trackSteps(track) { note(it) }
            play(steps, Pace(speed = 2.0, isMoved = true), VirtualClock(testScheduler))
            val expected = listOf(0L to "0", 500L to "test/1", 500L to "500", 1000L to "1000", 2000L to "test/4")
            assertEquals(expected, done)
        }

    @Test
    fun aLoopStartsAgainASecondAfterTheEnd() =
        runTest {
            val shown = mutableListOf<EpochNanos>()
            val steps =
                listOf(10, 13).map { second ->
                    Step(exampleTime(second)) {
                        note("$second")
                        shown += it.shown(exampleTime(second))
                    }
                }
            val playing = launch { play(steps, Pace(isLoop = true), VirtualClock(testScheduler)) }
            advanceTimeBy(8.seconds + 1.seconds)
            playing.cancel()
            assertEquals(listOf(0L to "10", 3000L to "13", 4000L to "10", 7000L to "13", 8000L to "10"), done)
            assertEquals(setOf(exampleTime(10), exampleTime(13)), shown.toSet())
        }

    @Test
    fun onlyTheStartOfATopicIsRewritten() {
        assertEquals("b/x/a/", Rewrite("a/", "b/").apply("a/x/a/"))
        assertEquals("x/a/", Rewrite("a/", "b/").apply("x/a/"))
    }
}
