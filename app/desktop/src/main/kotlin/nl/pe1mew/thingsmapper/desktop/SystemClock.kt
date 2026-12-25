// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.io.path.Path

internal class SystemClock(
    private val uptime: Path = Path("/proc/uptime"),
    private val nanoTime: () -> Long = System::nanoTime,
) : Clock {
    private var slept = 0L

    override fun now(): EpochNanos = Instant.now().let { EpochNanos(it.epochSecond * NANOS + it.nano) }

    /**
     * On Linux the clock of Java stands still while a laptop sleeps; the uptime of the system goes on, but only in
     * steps of 10 ms. So the difference between them counts, once it has grown by more than such steps explain.
     */
    @Synchronized
    override fun monotonicNanos(): Long {
        val awake = nanoTime()
        val gap = (sinceBoot() ?: return awake) - awake
        if (gap > slept + STEPS || slept == 0L) slept = gap
        return awake + slept
    }

    private fun sinceBoot(): Long? =
        try {
            Files
                .readString(uptime)
                .substringBefore(' ')
                .toDoubleOrNull()
                ?.let { (it * NANOS).toLong() }
        } catch (_: IOException) {
            null
        }

    private companion object {
        const val NANOS = 1_000_000_000L
        const val STEPS = 50_000_000L
    }
}
