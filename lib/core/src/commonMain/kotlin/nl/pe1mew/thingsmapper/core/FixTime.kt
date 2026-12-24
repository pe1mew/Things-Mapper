// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The time on the scale of the fixes: the time of the latest one plus what has passed since. So
 * a phone or a Raspberry Pi whose clock is off does not shift positions (TDS-10.5). Without a fix
 * it is the wall clock.
 */
internal class FixTime(
    private val clock: Clock,
) {
    private class Mark(
        val time: EpochNanos,
        val monotonic: Long,
    )

    @Volatile
    private var mark: Mark? = null

    fun now(): EpochNanos = mark?.let { it.time + (clock.monotonicNanos() - it.monotonic).nanoseconds } ?: clock.now()

    fun seen(fix: Fix) {
        val now = clock.monotonicNanos()
        val last = mark
        // An older fix counts only when no newer one comes: then the newer one had a wrong time
        val counts = last == null || fix.time >= last.time || (now - last.monotonic).nanoseconds > PATIENCE
        if (fix.source in receivers && counts) mark = Mark(fix.time, now)
    }

    private companion object {
        val PATIENCE = 10.seconds

        /** The others tell the time of the device's own clock, or a position from a while ago. */
        val receivers = setOf(PositionLabel.GPS, PositionLabel.NMEA, PositionLabel.CAR, PositionLabel.FUSED)
    }
}
