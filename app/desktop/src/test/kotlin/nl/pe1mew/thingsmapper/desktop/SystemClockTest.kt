// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Files
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeText
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemClockTest {
    private val uptime = Files.createTempFile("uptime", null)
    private var nanos = 5_000_000_000L
    private val clock = SystemClock(uptime) { nanos }

    @AfterTest
    fun clean() {
        uptime.deleteIfExists()
    }

    private fun after(
        awake: Long,
        text: String,
    ): Long {
        nanos += awake
        uptime.writeText(text)
        return clock.monotonicNanos()
    }

    @Test
    fun theTimeThatTheComputerSleptCounts() {
        val start = after(0, "100.00 1.0\n")
        assertEquals(1_000_000_000, after(1_000_000_000, "101.00 1.0\n") - start)
        assertEquals(3_602_000_000_000, after(1_000_000_000, "3702.00 1.0\n") - start)
    }

    @Test
    fun theStepsOfTheUptimeDoNotShow() {
        val start = after(0, "100.00 1.0\n")
        assertEquals(4_000_000, after(4_000_000, "100.01 1.0\n") - start)
        assertEquals(9_000_000, after(5_000_000, "100.00 1.0\n") - start)
    }

    @Test
    fun worksWithoutAnUptime() {
        uptime.deleteIfExists()
        val start = clock.monotonicNanos()
        nanos += 7
        assertEquals(7, clock.monotonicNanos() - start)
    }

    @Test
    fun theWallClockIsThatOfTheSystem() {
        assertTrue(abs(clock.now().value / 1_000_000 - System.currentTimeMillis()) < 1000)
    }
}
