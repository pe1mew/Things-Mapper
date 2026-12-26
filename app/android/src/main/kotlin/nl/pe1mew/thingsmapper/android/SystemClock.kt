// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import java.time.Instant

internal object SystemClock : Clock {
    private const val NANOS = 1_000_000_000L

    override fun now(): EpochNanos = Instant.now().let { EpochNanos(it.epochSecond * NANOS + it.nano) }

    /** Goes on while the phone sleeps. */
    override fun monotonicNanos(): Long = android.os.SystemClock.elapsedRealtimeNanos()
}
