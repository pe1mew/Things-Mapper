// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.StateFlow

public interface Clock {
    /** The wall clock; it may jump, on a Raspberry Pi without network above all. */
    public fun now(): EpochNanos

    /** Only for the time between two calls; it never jumps, and goes on while the device sleeps. */
    public fun monotonicNanos(): Long
}

public enum class LogLevel {
    VERBOSE,
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

public interface Log {
    public fun log(
        level: LogLevel,
        tag: String,
        throwable: Throwable? = null,
        message: () -> String,
    )
}

public enum class NetworkKind {
    WIFI,
    WIRED,
    CELLULAR,
    OTHER,
}

/** [kind] is null without a network. */
public data class NetworkState(
    val online: Boolean,
    val kind: NetworkKind?,
)

public interface Connectivity {
    public val network: StateFlow<NetworkState>
}
