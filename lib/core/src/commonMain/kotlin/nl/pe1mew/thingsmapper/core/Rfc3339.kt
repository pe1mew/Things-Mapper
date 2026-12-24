// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Instant

/** Timestamps in JSON, with up to nanosecond precision (FDS §3.2). */
public object Rfc3339 {
    private const val NANOS_PER_SECOND = 1_000_000_000L

    /** What fits in 64 bits of nanoseconds; so the "zero time" of the year 1 is no time either. */
    private val seconds = Long.MIN_VALUE / NANOS_PER_SECOND + 1 until Long.MAX_VALUE / NANOS_PER_SECOND

    /** Null when [text] is no such timestamp. */
    public fun parse(text: String): EpochNanos? =
        Instant
            .parseOrNull(text)
            ?.takeIf { it.epochSeconds in seconds }
            ?.let { EpochNanos(it.epochSeconds * NANOS_PER_SECOND + it.nanosecondsOfSecond) }

    public fun format(time: EpochNanos): String =
        Instant
            .fromEpochSeconds(time.value.floorDiv(NANOS_PER_SECOND), time.value.mod(NANOS_PER_SECOND))
            .toString()
}
