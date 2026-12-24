// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Rfc3339
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RecordingTest {
    private fun message(
        seconds: Int,
        text: String = "x",
    ) = RecordedMessage(exampleTime(seconds), "a/b", text.encodeToByteArray())

    private fun time(text: String) = checkNotNull(Rfc3339.parse(text))

    @Test
    fun aLineIsAsTheDesignHasIt() {
        val time = EpochNanos(1_790_000_000_123_999_999)
        val line = RecordedMessage(time, "v3/\"é\"/up", byteArrayOf(0, -1, 10)).toLine()
        assertEquals("""{"t":1790000000123,"topic":"v3/\"é\"/up","payload":"AP8K"}""", line)
        val read = RecordedMessage.parse(sequenceOf(line)).single()
        assertEquals(EpochNanos(1_790_000_000_123_000_000), read.time)
        assertEquals("v3/\"é\"/up", read.topic)
        assertContentEquals(byteArrayOf(0, -1, 10), read.payload)
    }

    @Test
    fun messagesComeInTheOrderOfTheirTimes() {
        val lines = listOf(message(2, "c"), message(1, "a"), message(1, "b")).map { it.toLine() }
        val read = RecordedMessage.parse((lines + "" + "  ").asSequence())
        assertEquals(listOf("a", "b", "c"), read.map { it.payload.decodeToString() })
    }

    @Test
    fun aWrongLineIsNamed() {
        val wrong =
            listOf(
                "text",
                "[]",
                """{"t":1,"topic":"a"}""",
                """{"t":1.5,"topic":"a","payload":""}""",
                """{"t":-1,"topic":"a","payload":""}""",
                """{"t":9223372036854775807,"topic":"a","payload":""}""",
                """{"t":1,"topic":null,"payload":""}""",
                """{"t":1,"topic":"a","payload":{}}""",
                """{"t":1,"topic":"a","payload":"%"}""",
            )
        for (line in wrong) {
            val error =
                assertFailsWith<IllegalArgumentException>(line) {
                    RecordedMessage.parse(sequenceOf(message(1).toLine(), line))
                }
            assertTrue("line 2 " in error.message.orEmpty(), error.message)
        }
    }

    @Test
    fun theTimelineKeepsThePace() {
        val timeline = Timeline(from = exampleTime(10), start = exampleTime(100))
        assertEquals(exampleTime(100), timeline.due(exampleTime(10)))
        assertEquals(exampleTime(130), timeline.due(exampleTime(40)))
        assertEquals(exampleTime(160), timeline.again(30.seconds).due(exampleTime(40)))
        val fast = Timeline(from = exampleTime(10), start = exampleTime(100), speed = 4.0)
        assertEquals(exampleTime(100) + 7500.milliseconds, fast.due(exampleTime(40)))
        assertEquals(exampleTime(100) + 15.seconds, fast.again(30.seconds).due(exampleTime(40)))
        for (speed in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { Timeline(exampleTime(0), exampleTime(0), speed) }
        }
    }

    @Test
    fun timesStayAsTheyWereUnlessTheyMove() {
        val payload = """{"received_at":"2026-12-23T14:32:04Z"}""".encodeToByteArray()
        val timeline = Timeline(from = exampleTime(10), start = exampleTime(100))
        assertSame(payload, timeline.shown(payload))
        assertEquals(exampleTime(40), timeline.shown(exampleTime(40)))
    }

    /** Every time in the message, with its fraction and its zone; numbers and other texts stay. */
    @Test
    fun timesInAMessageMoveAlong() {
        val start = time("2026-12-23T14:32:00Z")
        val timeline = Timeline(start, start + 10.minutes, isMoved = true)
        val text =
            """{"a":"2026-12-23T14:32:04.123456789Z","b":["2026-12-23T15:32:04+01:00","2026-12-23"],""" +
                """"c":"9999-99-99T99:99:99Z","timestamp":1790000000,"timeSinceGpsEpoch":"1450000000s"}"""
        val moved =
            """{"a":"2026-12-23T14:42:04.123456789Z","b":["2026-12-23T14:42:04Z","2026-12-23"],""" +
                """"c":"9999-99-99T99:99:99Z","timestamp":1790000000,"timeSinceGpsEpoch":"1450000000s"}"""
        assertEquals(moved, timeline.shown(text.encodeToByteArray()).decodeToString())
        assertEquals(start + 11.minutes, timeline.shown(start + 1.minutes))
    }

    @Test
    fun aMessageThatIsNoTextDoesNotChange() {
        val timeline = Timeline(exampleTime(0), exampleTime(100), isMoved = true)
        val payload = byteArrayOf(-1) + "2026-12-23T14:32:04Z".encodeToByteArray()
        assertContentEquals(payload, timeline.shown(payload))
    }
}
