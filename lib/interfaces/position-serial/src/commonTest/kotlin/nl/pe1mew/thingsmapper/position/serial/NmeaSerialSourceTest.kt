// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** TC-PO-06 in virtual time; the test with a real port is `SerialPortTest`. */
@OptIn(ExperimentalCoroutinesApi::class)
class NmeaSerialSourceTest {
    private class Input : SerialInput {
        var waiting = ""
        var isThere = true
        var isOpen = true

        override suspend fun read(buffer: ByteArray): Int {
            if (waiting.isEmpty()) delay(200.milliseconds)
            val bytes = waiting.encodeToByteArray().also { waiting = "" }
            bytes.copyInto(buffer)
            return if (isThere) bytes.size else -1
        }

        override fun close() {
            isOpen = false
        }
    }

    private class Bed(
        private val scope: TestScope,
    ) {
        var next: () -> Opened = { Opened.Refused(SourceProblem.NOT_CONNECTED) }
        var attempts = 0
        val fixes = mutableListOf<Fix>()
        val source =
            NmeaSerialSource(VirtualClock(scope.testScheduler), builtAt, StandardTestDispatcher(scope.testScheduler)) {
                attempts++
                next()
            }

        fun wait(time: Duration) {
            scope.advanceTimeBy(time)
            scope.runCurrent()
        }

        fun assertProblem(problem: SourceProblem) =
            assertEquals<SourceStatus>(SourceStatus.Unavailable(problem), source.status.value)

        fun assertRunning() = assertEquals<SourceStatus>(SourceStatus.Running, source.status.value)
    }

    private fun test(run: suspend Bed.() -> Unit) =
        runTest {
            val bed = Bed(this)
            backgroundScope.launch { bed.source.fixes.toList(bed.fixes) }
            runCurrent()
            bed.source.start()
            // A source that keeps running would keep a failed test busy for ever
            try {
                bed.run()
            } finally {
                bed.source.stop()
            }
            assertEquals<SourceStatus>(SourceStatus.Stopped, bed.source.status.value)
        }

    @Test
    fun positionsFlow() =
        test {
            val input = Input()
            next = { Opened.Port(input) }
            wait(1.seconds)
            assertRunning()
            input.waiting = "0*11\r\n$GGA\r\n$GSA\r\n${RMC.dropLast(1)}7\r\n$RMC\r\n"
            wait(1.seconds)
            assertEquals(listOf(time("2026-12-23T14:32:04Z")), fixes.map { it.time })
            assertEquals(1, source.faulty.value)
            source.stop()
            assertEquals(false, input.isOpen)
        }

    @Test
    fun aReceiverThatComesBack() =
        test {
            wait(1.seconds)
            assertProblem(SourceProblem.NOT_CONNECTED)
            val first = Input()
            next = { Opened.Port(first) }
            wait(4.seconds)
            assertRunning()
            first.isThere = false
            next = { Opened.Refused(SourceProblem.NOT_CONNECTED) }
            wait(1.seconds)
            assertProblem(SourceProblem.NOT_CONNECTED)
            assertEquals(false, first.isOpen)
            val second = Input().also { it.waiting = "$RMC\n$GGA\n" }
            next = { Opened.Port(second) }
            wait(5.seconds)
            assertRunning()
            assertEquals(1, fixes.size)
        }

    @Test
    fun thePortIsTriedEveryFiveSeconds() =
        test {
            next = { Opened.Refused(SourceProblem.IN_USE) }
            wait(1.seconds)
            assertProblem(SourceProblem.IN_USE)
            assertEquals(1, attempts)
            wait(10.seconds)
            assertEquals(3, attempts)
            source.start()
            wait(5.seconds)
            assertEquals(4, attempts)
        }

    @Test
    fun nothingThatCanBeRead() =
        test {
            val input = Input()
            next = { Opened.Port(input) }
            wait(4.seconds)
            assertRunning()
            input.waiting = "\$noise\n\$noise\n"
            wait(1200.milliseconds)
            assertProblem(SourceProblem.UNREADABLE)
            assertEquals(2, source.faulty.value)
            // Right sentences without a position are enough
            input.waiting = "\$GPRMC,143150.000,V,,,,,,,231226,,,N*49\n"
            wait(1.seconds)
            assertRunning()
        }

    @Test
    fun aRefusalFromTheStartIsToldAtOnce() =
        test {
            next = { Opened.Refused(SourceProblem.NO_PERMISSION) }
            wait(1.seconds)
            assertProblem(SourceProblem.NO_PERMISSION)
        }

    /** Else a receiver that is plugged in again could end the session (FDS-2.3). */
    @Test
    fun aRefusalAfterItWorkedIsToldTheSecondTime() =
        test {
            val input = Input()
            next = { Opened.Port(input) }
            wait(1.seconds)
            input.isThere = false
            next = { Opened.Refused(SourceProblem.NO_PERMISSION) }
            wait(6.seconds)
            assertProblem(SourceProblem.NOT_CONNECTED)
            wait(5.seconds)
            assertProblem(SourceProblem.NO_PERMISSION)
        }
}
