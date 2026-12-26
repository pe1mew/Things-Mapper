// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration

/** The states of FDS §5.1; those of the links and of the position are published beside it. */
public sealed interface SessionState {
    /** [ended] is what the last stop left, for the summary. */
    public data class Idle(
        val ended: StopSummary? = null,
    ) : SessionState

    public data class Starting(
        val session: Session,
    ) : SessionState

    public data class Running(
        val session: Session,
    ) : SessionState

    public data class Stopping(
        val session: Session,
    ) : SessionState

    public data class Error(
        val session: Session,
        val error: SessionError,
    ) : SessionState
}

public data class StopSummary(
    val session: SessionId,
    /** Measurements that waited for upload, also of an earlier interrupted session. */
    val notSent: Int,
)

/** Why a session ended by itself (FDS §5.1). */
public sealed interface SessionError {
    public data class Link(
        val binding: BindingId,
        val error: LinkError.Terminal,
    ) : SessionError

    /** While the session needs the position of the app. */
    public data object PermissionWithdrawn : SessionError

    /** The database cannot be written. */
    public data class Storage(
        val message: String,
    ) : SessionError

    /** A fault in the app itself. */
    public data class Internal(
        val message: String,
    ) : SessionError
}

/** What changes on the map and in the indicators while a session runs. */
public sealed interface SessionEvent {
    /** A new measurement; its position may be provisional still. */
    public data class Stored(
        val measurement: Measurement,
    ) : SessionEvent

    /** Its position has settled, or a copy of the uplink brought more receptions. */
    public data class Changed(
        val measurement: Measurement,
    ) : SessionEvent

    /** The node turned out to send its own position (FDS-4.6). */
    public data class SendsPosition(
        val session: SessionId,
        val profile: ProfileId,
        val device: String,
    ) : SessionEvent

    /** The track of the session goes on to [fix] (FDS-4.5). */
    public data class Moved(
        val session: SessionId,
        val fix: Fix,
    ) : SessionEvent
}

/** The upload workers as a session sees them (TDS-2.3); they live longer than a session. */
public interface UploadControl {
    /** The first item of a session may try a target that is paused (FDS-10.2). */
    public fun sessionStarted()

    /** There are new items. */
    public fun wake()

    /**
     * Starts no new request, lets those under way finish within [limit] and breaks off the others.
     * Then runs [block], and only after it goes on with what waits.
     */
    public suspend fun <T> pause(
        limit: Duration,
        block: suspend () -> T,
    ): T
}

public data class SessionSettings(
    val position: PositionSettings = PositionSettings(),
    /** Joins copies of an uplink into one measurement (FDS-3.5). */
    val mergeDuplicates: Boolean = false,
)

/** The stores that a session writes to. */
public class SessionStores(
    public val sessions: SessionStore,
    public val measurements: MeasurementStore,
    public val fixes: FixStore,
    public val outbox: OutboxStore,
    public val profiles: ProfileStore,
)

/** What a session uses and does not own. */
public class SessionServices(
    public val stores: SessionStores,
    public val position: CurrentPosition,
    public val uploads: UploadControl,
    public val diagnostics: Diagnostics,
    public val clock: Clock,
    /** Read anew for every message, so that a change counts at once. */
    public val settings: () -> SessionSettings = { SessionSettings() },
)
