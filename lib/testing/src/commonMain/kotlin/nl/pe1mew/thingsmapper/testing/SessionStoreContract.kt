// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.TargetId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

public abstract class SessionStoreContract : StorageContract() {
    @Test
    public fun aSessionComesBackAsItWas(): TestResult =
        test {
            val running = exampleSession()
            val imported = exampleSession("session-2", exampleTime(5), profile = null).copy(imported = true)
            sessions.start(running)
            sessions.start(imported)
            assertEquals(listOf(imported, running), sessions.sessions().first())
            assertEquals(imported, sessions.session(imported.id))
            assertNull(sessions.session(SessionId("another")))
        }

    @Test
    public fun aSessionEndsOnce(): TestResult =
        test {
            val id = SessionId("session-1")
            sessions.start(exampleSession())
            sessions.end(id, exampleTime(60), SessionEnd.STOP)
            sessions.end(id, exampleTime(90), SessionEnd.INTERRUPTED)
            val ended = exampleSession().copy(endedAt = exampleTime(60), endedBy = SessionEnd.STOP)
            assertEquals(listOf(ended), sessions.sessions().first())
            assertEquals(emptyList(), sessions.unfinished())
        }

    @Test
    public fun theLastRecordIsAMeasurementAFixOrTheStart(): TestResult =
        test {
            sessions.start(exampleSession("empty", exampleTime(0)))
            sessions.start(exampleSession("measured", exampleTime(1)))
            store(exampleMeasurement(session = "measured", seconds = 30))
            sessions.start(exampleSession("tracked", exampleTime(2)))
            store(exampleMeasurement("m-2", session = "tracked", seconds = 30))
            fixes.append(SessionId("tracked"), exampleFix(40))
            sessions.start(exampleSession("imported").copy(imported = true))
            val last: List<Pair<String, EpochNanos>> =
                sessions.unfinished().map { it.session.id.value to it.lastRecord }
            val expected = listOf("empty" to 0, "measured" to 31, "tracked" to 40)
            assertEquals(expected.map { (id, seconds) -> id to exampleTime(seconds) }, last)
        }

    @Test
    public fun theSummaryCountsWhatBelongsToTheSession(): TestResult =
        test {
            sessions.start(exampleSession())
            sessions.start(exampleSession("other"))
            store(exampleMeasurement(), exampleItem(), exampleItem(target = TargetId.TTNMAPPER))
            store(exampleMeasurement("m-2"), exampleItem("m-2", state = OutboxState.WITHHELD))
            store(exampleMeasurement("m-3", position = null))
            store(exampleMeasurement("m-4", "other"), exampleItem("m-4"))
            val summary = checkNotNull(sessions.summary(SessionId("session-1")).first())
            assertEquals(exampleSession(), summary.session)
            assertEquals(listOf(3L, 2L, 6L), summary.run { listOf(measurements, withPosition, receptions) })
            val custom = mapOf(OutboxState.PENDING to 1L, OutboxState.WITHHELD to 1L)
            val expected = mapOf(TargetId.CUSTOM to custom, TargetId.TTNMAPPER to mapOf(OutboxState.PENDING to 1L))
            assertEquals(expected, summary.uploads)
        }

    @Test
    public fun theSummaryFollowsTheSession(): TestResult =
        test {
            sessions.start(exampleSession())
            var seen = 0L
            sessions.summary(SessionId("session-1")).first { summary ->
                assertEquals(seen, summary?.measurements)
                if (seen < 3) store(exampleMeasurement("m-${++seen}"), exampleItem("m-$seen")).let { false } else true
            }
        }

    @Test
    public fun aDeletedSessionTakesAllThatIsItsOwn(): TestResult =
        test {
            val gone = SessionId("session-1")
            sessions.start(exampleSession())
            sessions.start(exampleSession("other"))
            store(exampleMeasurement(), exampleItem())
            store(exampleMeasurement("m-2", "other"), exampleItem("m-2"))
            fixes.append(gone, exampleFix(1))
            sessions.delete(setOf(gone))
            assertNull(sessions.summary(gone).first())
            assertEquals(emptyList(), measurements.measurements(gone).toList())
            assertEquals(emptyList(), fixes.between(gone, exampleTime(0), exampleTime(9)))
            assertEquals(listOf("m-2"), outbox.nextBatch(TargetId.CUSTOM, 9).map { it.measurementId.value })
            // The ids are free again, so nothing of it was left behind
            sessions.start(exampleSession())
            store(exampleMeasurement(), exampleItem())
        }
}
