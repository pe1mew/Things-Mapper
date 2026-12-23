// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.jvm.JvmInline
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/** A power level in dBm, such as an RSSI. */
@JvmInline
public value class Dbm(
    public val value: Double,
) : Comparable<Dbm> {
    override fun compareTo(other: Dbm): Int = value.compareTo(other.value)
}

/** A ratio in dB, such as an SNR. */
@JvmInline
public value class Db(
    public val value: Double,
)

/** A frequency or a bandwidth. */
@JvmInline
public value class Hz(
    public val value: Long,
) {
    public companion object {
        /** Reads the decimal string that JSON uses for 64-bit integers; null when it holds no such number. */
        public fun parse(text: String): Hz? = text.trim().toLongOrNull()?.let(::Hz)
    }
}

/** A point in time in UTC, in nanoseconds since the Unix epoch (REQ-F-047). */
@JvmInline
public value class EpochNanos(
    public val value: Long,
) : Comparable<EpochNanos> {
    override fun compareTo(other: EpochNanos): Int = value.compareTo(other.value)

    public operator fun minus(other: EpochNanos): Duration = (value - other.value).nanoseconds

    public operator fun plus(duration: Duration): EpochNanos = EpochNanos(value + duration.inWholeNanoseconds)
}
