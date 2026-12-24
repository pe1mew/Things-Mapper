// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.DiscardScope
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.OutboxStore
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import kotlin.time.Duration.Companion.hours

/** The longest wait between two attempts (FDS-10.2). */
private val LONGEST_WAIT = 1.hours

internal class SqlOutbox(
    private val access: DbAccess,
    private val clock: Clock,
) : OutboxStore {
    override suspend fun nextBatch(
        target: TargetId,
        limit: Int,
    ): List<OutboxItem> =
        access.write {
            val due = outboxQueries.due(target.name, clock.now().value, limit.toLong()).executeAsList()
            outboxQueries.setUnderWay(target.name, due.map { it.measurement_id })
            due.map { it.toModel().copy(state = OutboxState.IN_FLIGHT) }
        }

    override suspend fun save(item: OutboxItem) {
        access.write {
            outboxQueries.save(
                state = item.state.name,
                attempts = item.attempts.toLong(),
                next_attempt_at = item.nextAttemptAt.value,
                sendable_ms = item.sendableMs,
                last_error = item.lastError,
                last_response = item.lastResponse,
                measurement_id = item.measurementId.value,
                target = item.target.name,
            )
        }
    }

    override suspend fun discard(scope: DiscardScope): Int =
        access.write {
            when (scope) {
                DiscardScope.Everything -> {
                    val measurements = outboxQueries.waiting().executeAsOne()
                    outboxQueries.discardAll()
                    measurements
                }

                is DiscardScope.Switch -> {
                    val profile = scope.profile
                    if (profile == null) {
                        outboxQueries.discardTarget(scope.target.name).value
                    } else {
                        outboxQueries.discardProfile(scope.target.name, profile.value).value
                    }
                }
            }.toInt()
        }

    override suspend fun release(
        session: SessionId,
        targets: Set<TargetId>,
    ): Int =
        access.write {
            outboxQueries.release(clock.now().value, targets.map { it.name }, session.value).value.toInt()
        }

    override suspend fun withhold(target: TargetId): Int =
        access.write { outboxQueries.withhold(target.name).value.toInt() }

    override suspend fun recover(targets: Set<TargetId>): Int =
        access.write {
            outboxQueries.recoverUnderWay()
            outboxQueries.recoverClock((clock.now() + LONGEST_WAIT).value)
            outboxQueries.recoverTargets(targets.map { it.name }).value.toInt()
        }

    override suspend fun state(target: TargetId): TargetState =
        access.read {
            targetStateQueries.byTarget(target.name).executeAsOneOrNull()?.toModel() ?: TargetState(target)
        }

    override suspend fun save(state: TargetState) {
        access.write { targetStateQueries.save(state.toRow()) }
    }
}
