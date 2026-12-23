// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

public sealed interface SourceStatus {
    public data object Stopped : SourceStatus

    /** Works; whether there is a fix follows from the fixes. */
    public data object Running : SourceStatus

    public data class Unavailable(
        val problem: SourceProblem,
    ) : SourceStatus
}

public enum class SourceProblem {
    NO_PERMISSION,
    SWITCHED_OFF,
    NOT_CONNECTED,

    /** Something arrives, but it is not a position: a wrong speed or another device. */
    UNREADABLE,
}

/** A receiver, or a fixed position entered by hand (FDS-4.1). */
public interface PositionSource {
    public val fixes: Flow<Fix>
    public val status: StateFlow<SourceStatus>

    public suspend fun start()

    public suspend fun stop()
}
