// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public sealed interface SourceStatus {
    public data object Stopped : SourceStatus

    /** Works; whether there is a fix follows from the fixes. */
    public data object Running : SourceStatus

    public data class Unavailable(
        val problem: SourceProblem,
    ) : SourceStatus
}

public enum class SourceProblem {
    /** The user has not said where the position comes from (FDS-4.1). */
    NOT_CHOSEN,
    NO_PERMISSION,
    SWITCHED_OFF,
    NOT_CONNECTED,

    /** Another program has the port. */
    IN_USE,

    /** Nothing arrives that can be read: a wrong speed or another device. */
    UNREADABLE,

    /** Google Play services are not on this phone, or are too old. */
    NO_SERVICE,
}

private val NONE_FAULTY = MutableStateFlow(0L).asStateFlow()

/** A receiver, or a fixed position entered by hand (FDS-4.1). */
public interface PositionSource {
    public val fixes: Flow<Fix>
    public val status: StateFlow<SourceStatus>

    /** How many messages of the receiver were left out because of a fault in them, for the diagnostics. */
    public val faulty: StateFlow<Long> get() = NONE_FAULTY

    public suspend fun start()

    public suspend fun stop()
}
