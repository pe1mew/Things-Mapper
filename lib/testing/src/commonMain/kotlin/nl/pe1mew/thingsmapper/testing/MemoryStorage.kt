// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.DiscardScope
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventStore
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.FixStore
import nl.pe1mew.thingsmapper.core.Gateway
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.MeasurementStore
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.OutboxStore
import nl.pe1mew.thingsmapper.core.Place
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ProfileStore
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionStore
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.TargetStateStore
import nl.pe1mew.thingsmapper.core.UnfinishedSession
import nl.pe1mew.thingsmapper.core.Waiting
import kotlin.time.Duration.Companion.hours

/**
 * All stores in memory, for tests of what uses them. It passes the same contract suites as the
 * database, and all of it runs in the virtual time of a test.
 */
public class MemoryStorage(
    clock: Clock,
) {
    private val tables = Tables()

    /** Runs before every write: a test can make it wait, or throw as a database does. */
    public var beforeWrite: suspend () -> Unit
        get() = tables.beforeWrite
        set(value) {
            tables.beforeWrite = value
        }

    public val stores: Storage =
        Storage(
            MemorySessions(tables),
            MemoryMeasurements(tables),
            MemoryFixes(tables),
            MemoryOutbox(tables, clock),
            MemoryTargets(tables),
            MemoryProfiles(tables),
            MemoryEvents(tables),
        )
}

private class Tables {
    val sessions = linkedMapOf<SessionId, Session>()
    val measurements = linkedMapOf<MeasurementId, Measurement>()
    val fixes = mutableMapOf<SessionId, MutableMap<EpochNanos, Fix>>()
    val gateways = mutableMapOf<Pair<String?, String>, Gateway>()
    val outbox = linkedMapOf<Pair<MeasurementId, TargetId>, OutboxItem>()
    val targets = mutableMapOf<TargetId, TargetState>()
    val profiles = linkedMapOf<ProfileId, Profile>()
    var events = emptyList<DiagnosticsEvent>()

    var beforeWrite: suspend () -> Unit = {}
    private val changes = MutableStateFlow(0)

    suspend fun <T> write(block: Tables.() -> T): T {
        beforeWrite()
        return block().also { changes.value++ }
    }

    fun <T> watch(block: Tables.() -> T): Flow<T> = changes.map { block() }

    fun ofSession(session: SessionId): List<Measurement> =
        measurements.values
            .filter { it.sessionId == session }
            .sortedWith(compareBy({ it.time }, { it.id.value }))

    fun queue(items: List<OutboxItem>) {
        items.forEach { outbox[it.measurementId to it.target] = it }
    }

    /** Changes the state of all items that [match]; returns their number. */
    fun change(
        match: (OutboxItem) -> Boolean,
        to: (OutboxItem) -> OutboxItem,
    ): Int {
        val found = outbox.values.filter(match)
        queue(found.map(to))
        return found.size
    }
}

private class MemorySessions(
    private val tables: Tables,
) : SessionStore {
    override suspend fun start(session: Session) =
        tables.write {
            require(session.id !in sessions)
            sessions[session.id] = session
        }

    override suspend fun end(
        session: SessionId,
        at: EpochNanos,
        by: SessionEnd,
    ) = tables.write {
        val running = sessions[session]
        if (running != null && running.endedAt == null) sessions[session] = running.copy(endedAt = at, endedBy = by)
    }

    override fun sessions(): Flow<List<Session>> =
        tables.watch {
            sessions.values.sortedWith(compareByDescending<Session> { it.startedAt }.thenByDescending { it.id.value })
        }

    override fun summary(session: SessionId): Flow<SessionSummary?> =
        tables.watch {
            val own = ofSession(session)
            val items = own.flatMap { m -> outbox.values.filter { it.measurementId == m.id } }.groupBy { it.target }
            sessions[session]?.let { found ->
                SessionSummary(
                    session = found,
                    measurements = own.size.toLong(),
                    withPosition = own.count { it.position != null }.toLong(),
                    receptions = own.sumOf { it.receptions.size }.toLong(),
                    uploads =
                        items.mapValues { (_, all) ->
                            all.groupingBy { it.state }.eachCount().mapValues { it.value.toLong() }
                        },
                )
            }
        }

    override suspend fun session(id: SessionId): Session? = tables.sessions[id]

    override suspend fun unfinished(): List<UnfinishedSession> =
        tables.sessions.values.filter { it.endedAt == null && !it.imported }.sortedBy { it.startedAt }.map { session ->
            val received = tables.ofSession(session.id).map { it.receivedAt }
            UnfinishedSession(session, (received + tables.fixes[session.id]?.keys.orEmpty() + session.startedAt).max())
        }

    override suspend fun delete(sessions: Set<SessionId>) =
        tables.write {
            this.sessions -= sessions
            fixes -= sessions
            val gone = measurements.values.filter { it.sessionId in sessions }.map { it.id }
            measurements -= gone.toSet()
            outbox -= outbox.keys.filter { (measurement, _) -> measurement in gone }.toSet()
        }
}

private class MemoryMeasurements(
    private val tables: Tables,
) : MeasurementStore {
    override suspend fun storeUplink(uplink: StoredUplink) =
        tables.write {
            val new = uplink.measurement
            require(new.sessionId in sessions && new.id !in measurements)
            require(uplink.outbox.map { it.target }.let { it.size == it.toSet().size })
            measurements[new.id] = new
            uplink.gateways.forEach { gateways[it.networkId to it.gatewayId] = it }
            queue(uplink.outbox)
        }

    override suspend fun settle(
        measurement: Measurement,
        outbox: List<OutboxItem>,
    ) = tables.write {
        val stored = measurements.getValue(measurement.id)
        if (stored.position?.method == PositionMethod.PROJECTED) {
            val settled = stored.copy(position = measurement.position, positionAgeMs = measurement.positionAgeMs)
            measurements[measurement.id] = settled
            queue(outbox)
        }
    }

    override suspend fun merge(
        measurement: Measurement,
        gateways: List<Gateway>,
    ): Boolean =
        tables.write {
            val sent = setOf(OutboxState.IN_FLIGHT, OutboxState.DONE)
            val isOpen = outbox.values.none { it.measurementId == measurement.id && it.state in sent }
            if (isOpen) {
                measurements[measurement.id] =
                    measurements.getValue(measurement.id).copy(
                        receptions = measurement.receptions,
                        bestLevel = measurement.bestLevel,
                        pbOnly = measurement.pbOnly,
                    )
                gateways.forEach { this.gateways[it.networkId to it.gatewayId] = it }
            }
            isOpen
        }

    override fun measurements(session: SessionId): Flow<Measurement> =
        flow { tables.ofSession(session).forEach { emit(it) } }

    override suspend fun measurement(id: MeasurementId): Measurement? = tables.measurements[id]

    override suspend fun provisional(session: SessionId): List<Measurement> =
        tables.ofSession(session).filter { it.position?.method == PositionMethod.PROJECTED }

    override suspend fun newestPlace(): Place? =
        tables.measurements.values
            .filter { it.position != null }
            .maxByOrNull { it.receivedAt }
            ?.position
            ?.let { Place(it.lat, it.lon) }

    override suspend fun gateways(): List<Gateway> =
        tables.gateways.values.sortedWith(compareBy({ it.networkId.orEmpty() }, { it.gatewayId }))
}

private class MemoryFixes(
    private val tables: Tables,
) : FixStore {
    override suspend fun append(
        session: SessionId,
        fix: Fix,
    ) = tables.write {
        require(session in sessions)
        fixes.getOrPut(session) { mutableMapOf() }[fix.time] = fix
    }

    override suspend fun between(
        session: SessionId,
        from: EpochNanos,
        to: EpochNanos,
    ): List<Fix> =
        tables.fixes[session]
            ?.values
            .orEmpty()
            .filter { it.time in from..to }
            .sortedBy { it.time }
}

private val waiting = setOf(OutboxState.PENDING, OutboxState.RETRY)
private val given = setOf(OutboxState.EXPIRED, OutboxState.REJECTED)

private fun Tables.itemsIn(scope: DiscardScope): List<OutboxItem> =
    outbox.values.filter { item ->
        val measurement = measurements.getValue(item.measurementId)
        when (scope) {
            DiscardScope.Everything -> {
                item.state in waiting + OutboxState.IN_FLIGHT
            }

            is DiscardScope.Switch -> {
                val profile = sessions.getValue(measurement.sessionId).profileId
                item.target == scope.target && (scope.profile ?: profile) == profile && item.state in waiting + given
            }

            is DiscardScope.OtherNetworks -> {
                item.target == scope.target && item.state in waiting + given &&
                    measurement.networkId?.startsWith(scope.networks) != true
            }
        }
    }

private class MemoryOutbox(
    private val tables: Tables,
    private val clock: Clock,
) : OutboxStore {
    override suspend fun nextBatch(
        target: TargetId,
        limit: Int,
    ): List<OutboxItem> =
        tables.write {
            outbox.values
                .filter { it.target == target && it.state in waiting && it.nextAttemptAt <= clock.now() }
                .sortedWith(
                    compareBy({ measurements.getValue(it.measurementId).receivedAt }, { it.measurementId.value }),
                ).take(limit)
                .map { it.copy(state = OutboxState.IN_FLIGHT) }
                .also(::queue)
        }

    override suspend fun save(item: OutboxItem) =
        tables.write {
            outbox[item.measurementId to item.target]?.let { queue(listOf(item.copy(checkResult = it.checkResult))) }
                ?: Unit
        }

    override suspend fun waiting(target: TargetId): Waiting {
        val items = tables.outbox.values.filter { it.target == target }
        val open = items.filter { it.state in waiting }
        val underWay = items.count { it.state == OutboxState.IN_FLIGHT }
        return Waiting(open.size + underWay, open.minOfOrNull { it.nextAttemptAt })
    }

    override suspend fun hasten(target: TargetId) {
        tables.write {
            val now = clock.now()
            change({ it.target == target && it.state in waiting && it.nextAttemptAt > now }) {
                it.copy(nextAttemptAt = now)
            }
        }
    }

    override suspend fun discard(scope: DiscardScope): Int =
        tables.write {
            val items = itemsIn(scope)
            change({ it in items }) { it.copy(state = OutboxState.DISCARDED) }
            items.distinctBy { it.measurementId }.size
        }

    override suspend fun wouldDiscard(scope: DiscardScope): Int =
        tables.itemsIn(scope).distinctBy { it.measurementId }.size

    override suspend fun release(
        session: SessionId,
        targets: Set<TargetId>,
        states: Set<OutboxState>,
    ): Int =
        tables.write {
            change({
                it.target in targets && it.state in states &&
                    measurements.getValue(it.measurementId).sessionId == session
            }) { it.copy(state = OutboxState.PENDING, attempts = 0, sendableMs = 0, nextAttemptAt = clock.now()) }
        }

    override suspend fun withhold(target: TargetId): Int =
        tables.write {
            change({ item ->
                val failed: CheckResult? = item.checkResult
                item.target == target && failed != null && item.state in waiting + given + OutboxState.DISCARDED
            }) { it.copy(state = OutboxState.WITHHELD) }
        }

    override suspend fun recover(targets: Set<TargetId>): Int =
        tables.write {
            val latest = clock.now() + 1.hours
            change({ it.state == OutboxState.IN_FLIGHT }) { it.copy(state = OutboxState.PENDING) }
            change({ it.state in waiting && it.nextAttemptAt > latest }) { it.copy(nextAttemptAt = latest) }
            change({ it.target !in targets && it.state in waiting + OutboxState.EXPIRED }) {
                it.copy(state = OutboxState.DISCARDED)
            }
        }
}

private class MemoryTargets(
    private val tables: Tables,
) : TargetStateStore {
    override suspend fun state(target: TargetId): TargetState = tables.targets[target] ?: TargetState(target)

    override suspend fun save(state: TargetState) = tables.write { targets[state.target] = state }
}

private class MemoryProfiles(
    private val tables: Tables,
) : ProfileStore {
    override fun profiles(): Flow<List<Profile>> = tables.watch { profiles.values.toList() }

    override suspend fun save(profile: Profile) = tables.write { profiles[profile.id] = profile }

    override suspend fun update(
        profile: ProfileId,
        change: (Profile) -> Profile,
    ) = tables.write {
        profiles[profile]?.let { profiles[profile] = change(it) } ?: Unit
    }

    override suspend fun delete(profile: ProfileId) = tables.write { profiles -= profile }
}

private class MemoryEvents(
    private val tables: Tables,
) : EventStore {
    override suspend fun add(event: DiagnosticsEvent) = tables.write { events = (events + event).takeLast(KEPT) }

    override fun events(): Flow<List<DiagnosticsEvent>> = tables.watch { events }

    private companion object {
        const val KEPT = 500
    }
}
