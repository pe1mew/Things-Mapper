// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.jvm.JvmInline

/** Everything that one uplink writes, in one transaction (TDS-5.2). */
public data class StoredUplink(
    val measurement: Measurement,
    val gateways: List<Gateway>,
    /** Empty while the position is provisional. */
    val outbox: List<OutboxItem>,
)

/** The sessions of the local database (FDS-6). */
public interface SessionStore {
    public suspend fun start(session: Session)

    /** Does nothing for a session that has ended already. */
    public suspend fun end(
        session: SessionId,
        at: EpochNanos,
        by: SessionEnd,
    )

    /** Newest first. */
    public fun sessions(): Flow<List<Session>>

    /** Null when the session is not there, or no more. */
    public fun summary(session: SessionId): Flow<SessionSummary?>

    public suspend fun session(id: SessionId): Session?

    /** Sessions without an end, oldest first; imported ones are never among them. */
    public suspend fun unfinished(): List<UnfinishedSession>

    /** Deletes the sessions with all that belongs to them, and gives the space back. */
    public suspend fun delete(sessions: Set<SessionId>)
}

public interface MeasurementStore {
    public suspend fun storeUplink(uplink: StoredUplink)

    /**
     * Replaces the provisional position of [measurement] by its final one and writes its [outbox]
     * items, in one transaction. Does nothing when it has settled already.
     */
    public suspend fun settle(
        measurement: Measurement,
        outbox: List<OutboxItem>,
    )

    /**
     * Adds what a copy of the same uplink brought to [measurement], which has it already, and stores
     * the [gateways]. False, and nothing changes, when the measurement was uploaded or is under way.
     */
    public suspend fun merge(
        measurement: Measurement,
        gateways: List<Gateway>,
    ): Boolean

    /** Streams a session in the order of time, for the map and for exports. */
    public fun measurements(session: SessionId): Flow<Measurement>

    public suspend fun measurement(id: MeasurementId): Measurement?

    /** The measurements of [session] whose position is still provisional. */
    public suspend fun provisional(session: SessionId): List<Measurement>

    /** Where the newest measurement with a position was made; null without one. */
    public suspend fun newestPlace(): Place?

    /** The whole gateway registry (FDS-5.3). */
    public suspend fun gateways(): List<Gateway>
}

/** The stored track of every session (FDS-4.5). */
public interface FixStore {
    public suspend fun append(
        session: SessionId,
        fix: Fix,
    )

    /** The fixes [from] a time [to] another one, both included, in the order of time. */
    public suspend fun between(
        session: SessionId,
        from: EpochNanos,
        to: EpochNanos,
    ): List<Fix>
}

/** The profiles, without their secrets. */
public interface ProfileStore {
    /** In the order in which they were made. */
    public fun profiles(): Flow<List<Profile>>

    /** Adds a profile, or replaces the one with the same id. */
    public suspend fun save(profile: Profile)

    /** Changes a profile as it is stored now, in one transaction; nothing when it is not there. */
    public suspend fun update(
        profile: ProfileId,
        change: (Profile) -> Profile,
    )

    public suspend fun delete(profile: ProfileId)
}

/** The last 500 events (FDS-13.1). */
public interface EventStore {
    public suspend fun add(event: DiagnosticsEvent)

    /** Oldest first. */
    public fun events(): Flow<List<DiagnosticsEvent>>
}

/** Which waiting items are given up (TDS-5.2). */
public sealed interface DiscardScope {
    /** At *Stop*. */
    public data object Everything : DiscardScope

    /** When an upload is switched off: of a [target], or only of its sessions with one [profile]. */
    public data class Switch(
        val target: TargetId,
        val profile: ProfileId? = null,
    ) : DiscardScope

    /** What a new payload format of [target] cannot carry: all but the network ids that start with [networks]. */
    public data class OtherNetworks(
        val target: TargetId,
        val networks: String,
    ) : DiscardScope
}

/** What waits for a target or is under way to it, and when the next one is due; null when none waits. */
public data class Waiting(
    val items: Int,
    val nextAttemptAt: EpochNanos?,
)

public interface OutboxStore {
    /** Takes at most [limit] items that are due, oldest first, and marks them as under way. */
    public suspend fun nextBatch(
        target: TargetId,
        limit: Int,
    ): List<OutboxItem>

    public suspend fun waiting(target: TargetId): Waiting

    /** Stores an item after its answer; nothing when its measurement was deleted. */
    public suspend fun save(item: OutboxItem)

    /** What waits for its next attempt is due now. */
    public suspend fun hasten(target: TargetId)

    /** Returns the number of measurements that will not be sent, also when several targets waited for one. */
    public suspend fun discard(scope: DiscardScope): Int

    /** What [discard] would return now, for the question before it. */
    public suspend fun wouldDiscard(scope: DiscardScope): Int

    /** The items of [session] in one of the [states] wait again; returns their number. */
    public suspend fun release(
        session: SessionId,
        targets: Set<TargetId>,
        states: Set<OutboxState>,
    ): Int

    /**
     * Withholds the items of [target] that failed the upload check and were queued all the same,
     * when the user no longer wants that (FDS-10.5). Items sent or under way stay as they are.
     */
    public suspend fun withhold(target: TargetId): Int

    /**
     * The start-up step (TDS-5.2): what was under way waits again, no attempt lies further ahead
     * than the longest wait, and what waits for a target other than [targets] is given up.
     * Returns the number of items given up.
     */
    public suspend fun recover(targets: Set<TargetId>): Int
}

/** Keeps whether a target is paused, and why, over a restart (REQ-F-172). */
public interface TargetStateStore {
    public suspend fun state(target: TargetId): TargetState

    public suspend fun save(state: TargetState)
}

/** A password, key or token. Its text appears only where it is used, never in a log. */
public class Secret(
    private val value: String,
) {
    public fun reveal(): String = value

    override fun toString(): String = "***"

    override fun equals(other: Any?): Boolean = other is Secret && other.value == value

    override fun hashCode(): Int = value.hashCode()
}

/** The name under which a secret is kept. */
@JvmInline
public value class SecretRef(
    public val value: String,
)

public interface SecretStore {
    public suspend fun put(
        ref: SecretRef,
        value: Secret,
    )

    public suspend fun get(ref: SecretRef): Secret?

    public suspend fun delete(ref: SecretRef)
}
