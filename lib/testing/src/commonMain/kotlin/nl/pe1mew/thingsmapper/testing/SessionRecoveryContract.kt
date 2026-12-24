// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionRecovery
import nl.pe1mew.thingsmapper.core.TargetId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The start-up step on a real database (FDS-2.5, REQ-NF-010). */
public abstract class SessionRecoveryContract : StorageContract() {
    private val session = SessionId("session-1")

    /** As the pipeline does it: only what has a position is meant for upload. */
    private suspend fun Storage.recover(): Recovery =
        SessionRecovery(sessions, measurements, fixes, outbox, { measurement, _ ->
            listOf(exampleItem(measurement.id.value)).filter { measurement.position != null }
        }).run(setOf(TargetId.CUSTOM))

    private fun provisional(id: String): Measurement =
        exampleMeasurement(id, seconds = 10, position = examplePosition(PositionMethod.PROJECTED))

    @Test
    public fun withoutAnInterruptionNothingHappens(): TestResult =
        test {
            sessions.start(exampleSession())
            sessions.end(session, exampleTime(5), SessionEnd.STOP)
            assertEquals(Recovery(emptyList(), 0), recover())
        }

    @Test
    public fun aProvisionalPointSettlesOnTheTrackAndIsQueued(): TestResult =
        test {
            sessions.start(exampleSession())
            fixes.append(session, exampleFix(9, lat = 52.0))
            fixes.append(session, exampleFix(11, lat = 53.0))
            store(provisional("m-1"))
            val interrupted = recover().sessions.single()
            assertEquals(Triple(session, exampleTime(11), 1L), interrupted.run { Triple(session, endedAt, waiting) })
            val settled = measurements.measurements(session).toList().single()
            assertEquals(PositionMethod.INTERPOLATED, settled.position?.method)
            assertEquals(52.5, assertNotNull(settled.position).lat, 1e-9)
            assertEquals(1000, settled.positionAgeMs)
            // What does not depend on the track stays as it was
            assertEquals(provisional("m-1").copy(position = settled.position, positionAgeMs = 1000), settled)
            assertEquals(listOf("m-1"), outbox.nextBatch(TargetId.CUSTOM, 9).map { it.measurementId.value })
        }

    @Test
    public fun withoutALaterFixTheNearestCounts(): TestResult =
        test {
            sessions.start(exampleSession())
            fixes.append(session, exampleFix(9))
            store(provisional("m-1"))
            recover()
            val settled = measurements.measurements(session).toList().single()
            assertEquals(PositionMethod.NEAREST, settled.position?.method)
            assertEquals(exampleTime(9), settled.position?.fixTime)
        }

    @Test
    public fun aGuessIsNeverSent(): TestResult =
        test {
            sessions.start(exampleSession())
            store(provisional("m-1"))
            assertEquals(0, recover().sessions.single().waiting)
            assertNull(
                measurements
                    .measurements(session)
                    .toList()
                    .single()
                    .position,
            )
        }

    @Test
    public fun theSessionEndsAndTheQueueStays(): TestResult =
        test {
            sessions.start(exampleSession())
            sessions.start(exampleSession("session-2", exampleTime(50)))
            OutboxState.entries.forEach { store(exampleMeasurement(it.name), exampleItem(it.name, state = it)) }
            val recovery = recover()
            assertEquals(
                listOf(exampleTime(2) to 3L, exampleTime(50) to 0L),
                recovery.sessions.map {
                    it.endedAt to
                        it.waiting
                },
            )
            val ends = sessions.sessions().first().map { it.endedBy to it.endedAt }
            assertEquals(listOf(50, 2).map { SessionEnd.INTERRUPTED to exampleTime(it) }, ends)
            // The step may be interrupted itself and run again
            assertEquals(Recovery(emptyList(), 0), recover())
        }
}
