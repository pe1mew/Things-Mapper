// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.DiscardScope
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.OutboxStore
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.TargetStateStore
import nl.pe1mew.thingsmapper.core.Waiting
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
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

    override suspend fun waiting(target: TargetId): Waiting =
        access.read {
            outboxQueries.waiting(target.name).executeAsOne().let {
                Waiting(it.items.toInt(), it.next_attempt_at?.let(::EpochNanos))
            }
        }

    override suspend fun hasten(target: TargetId) {
        access.write { outboxQueries.hasten(clock.now().value, target.name) }
    }

    override suspend fun discard(scope: DiscardScope): Int =
        access.write {
            when (scope) {
                DiscardScope.Everything -> count(scope).also { outboxQueries.discardAll() }
                is DiscardScope.Switch -> discard(scope)
                is DiscardScope.OtherNetworks -> discard(scope)
            }.toInt()
        }

    override suspend fun wouldDiscard(scope: DiscardScope): Int = access.read { count(scope).toInt() }

    override suspend fun release(
        session: SessionId,
        targets: Set<TargetId>,
        states: Set<OutboxState>,
    ): Int =
        access.write {
            val names = states.map { it.name }
            outboxQueries.release(clock.now().value, targets.map { it.name }, names, session.value).value.toInt()
        }

    override suspend fun withhold(target: TargetId): Int =
        access.write { outboxQueries.withhold(target.name).value.toInt() }

    override suspend fun recover(targets: Set<TargetId>): Int =
        access.write {
            outboxQueries.recoverUnderWay()
            outboxQueries.recoverClock((clock.now() + LONGEST_WAIT).value)
            outboxQueries.recoverTargets(targets.map { it.name }).value.toInt()
        }
}

internal class SqlTargetStates(
    private val access: DbAccess,
) : TargetStateStore {
    override suspend fun state(target: TargetId): TargetState =
        access.read {
            targetStateQueries.byTarget(target.name).executeAsOneOrNull()?.toModel() ?: TargetState(target)
        }

    override suspend fun save(state: TargetState) {
        access.write { targetStateQueries.save(state.toRow()) }
    }
}

private fun ThingsMapperDb.count(scope: DiscardScope): Long =
    when (scope) {
        DiscardScope.Everything -> {
            outboxQueries.waitingMeasurements()
        }

        is DiscardScope.Switch -> {
            scope.profile?.let { outboxQueries.countProfile(scope.target.name, it.value) }
                ?: outboxQueries.countTarget(scope.target.name)
        }

        is DiscardScope.OtherNetworks -> {
            outboxQueries.countOtherNetworks(scope.target.name, scope.networks)
        }
    }.executeAsOne()

private fun ThingsMapperDb.discard(scope: DiscardScope.Switch): Long =
    scope.profile?.let { outboxQueries.discardProfile(scope.target.name, it.value).value }
        ?: outboxQueries.discardTarget(scope.target.name).value

private fun ThingsMapperDb.discard(scope: DiscardScope.OtherNetworks): Long =
    outboxQueries.discardOtherNetworks(scope.target.name, scope.networks).value
