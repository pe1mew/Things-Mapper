// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.flow.Flow
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionStore
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UnfinishedSession
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb

internal class SqlSessions(
    private val access: DbAccess,
) : SessionStore {
    override suspend fun start(session: Session) {
        access.write { sessionQueries.insert(session.toRow()) }
    }

    override suspend fun end(
        session: SessionId,
        at: EpochNanos,
        by: SessionEnd,
    ) {
        access.write { sessionQueries.end(at.value, by.name, session.value) }
    }

    override fun sessions(): Flow<List<Session>> =
        access.watch("session") { sessionQueries.all().executeAsList().map { it.toModel() } }

    override fun summary(session: SessionId): Flow<SessionSummary?> =
        access.watch("session", "measurement", "outbox") {
            sessionQueries.byId(session.value).executeAsOneOrNull()?.let { summary(it.toModel()) }
        }

    override suspend fun session(id: SessionId): Session? =
        access.read { sessionQueries.byId(id.value).executeAsOneOrNull()?.toModel() }

    override suspend fun unfinished(): List<UnfinishedSession> =
        access.read { sessionQueries.unfinished().executeAsList().map { unfinished(it.toModel()) } }

    override suspend fun delete(sessions: Set<SessionId>) {
        access.write {
            sessions.forEach { sessionQueries.delete(it.value) }
            access.driver.returnSpace()
        }
    }
}

private fun ThingsMapperDb.summary(session: Session): SessionSummary {
    val id = session.id.value
    val counts = measurementQueries.counts(id).executeAsOne()
    val uploads = outboxQueries.counts(id).executeAsList().groupBy { TargetId.valueOf(it.target) }
    return SessionSummary(
        session = session,
        measurements = counts.total,
        withPosition = counts.with_position,
        receptions = receptionQueries.countOfSession(id).executeAsOne(),
        uploads = uploads.mapValues { (_, rows) -> rows.associate { OutboxState.valueOf(it.state) to it.items } },
    )
}

private fun ThingsMapperDb.unfinished(session: Session): UnfinishedSession {
    val received = measurementQueries.counts(session.id.value).executeAsOne().last_received
    val fix = fixQueries.last(session.id.value).executeAsOne().max
    return UnfinishedSession(session, EpochNanos(maxOf(session.startedAt.value, received ?: 0, fix ?: 0)))
}
