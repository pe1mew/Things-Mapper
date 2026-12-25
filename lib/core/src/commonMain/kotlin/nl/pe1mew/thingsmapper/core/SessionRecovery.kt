// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first

/** Decides which upload items a measurement gets once its position is final (FDS-10.1). */
public fun interface OutboxPlan {
    public suspend fun itemsFor(
        measurement: Measurement,
        session: Session,
    ): List<OutboxItem>
}

/** Nothing is sent of a measurement without a position, or with one that is a guess. */
internal suspend fun OutboxPlan.finalItems(
    measurement: Measurement,
    session: Session,
): List<OutboxItem> {
    val method = measurement.position?.method
    return if (method == null || method == PositionMethod.PROJECTED) emptyList() else itemsFor(measurement, session)
}

/** What the notice about an interruption says. */
public data class Recovery(
    val sessions: List<InterruptedSession>,
    /** Items for a target that this build does not have (FDS-10.1). */
    val givenUp: Int,
)

public data class InterruptedSession(
    val session: SessionId,
    val endedAt: EpochNanos,
    /** Measurements that are still to be sent, to the target that waits for most of them. */
    val waiting: Long,
)

/**
 * The start-up step after a crash or a power cut, before anything else uses the database (FDS-2.5).
 * Each part is a transaction of its own that may run twice, so the step survives an interruption itself.
 */
public class SessionRecovery(
    private val sessions: SessionStore,
    private val measurements: MeasurementStore,
    private val fixes: FixStore,
    private val outbox: OutboxStore,
    private val plan: OutboxPlan,
    private val settings: PositionSettings = PositionSettings(),
) {
    /** [targets] are the upload targets of this build. */
    public suspend fun run(targets: Set<TargetId>): Recovery {
        val givenUp = outbox.recover(targets)
        val interrupted =
            sessions.unfinished().map { (session, lastRecord) ->
                measurements.provisional(session.id).forEach { settle(it, session) }
                sessions.end(session.id, lastRecord, SessionEnd.INTERRUPTED)
                InterruptedSession(session.id, lastRecord, waiting(session.id))
            }
        return Recovery(interrupted, givenUp)
    }

    /**
     * The last session, when the system has closed the app and it could end that session in order: nothing has to be
     * put right then, but the user has to hear of it as well. Null for one of [known]; after [run].
     */
    internal suspend fun endedInOrder(known: Set<SessionId>): InterruptedSession? {
        val last = sessions.sessions().first().firstOrNull()
        val endedAt = last?.endedAt
        val isNews = last?.endedBy == SessionEnd.INTERRUPTED && last.id !in known
        return if (isNews && endedAt != null) InterruptedSession(last.id, endedAt, waiting(last.id)) else null
    }

    private suspend fun settle(
        measurement: Measurement,
        session: Session,
    ) {
        val received = measurement.receptionTime ?: return
        val track = fixes.between(session.id, received + -settings.freshnessWindow, received + settings.freshnessWindow)
        val placement = Placement.onTrack(received, received, track, settings, settle = true)
        // Without a fix near it the measurement has no position; the guess is never sent
        val settled = measurement.settledBy(placement)
        measurements.settle(settled, plan.finalItems(settled, session))
    }

    private suspend fun waiting(session: SessionId): Long =
        sessions
            .summary(session)
            .first()
            ?.uploads
            .orEmpty()
            .values
            .maxOfOrNull { counts ->
                counts.filterKeys { it == OutboxState.PENDING || it == OutboxState.RETRY }.values.sum()
            }
            ?: 0
}
