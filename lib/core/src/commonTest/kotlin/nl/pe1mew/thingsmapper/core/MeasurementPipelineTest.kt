// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class MeasurementPipelineTest {
    private fun Measurement.lat() = assertNotNull(position).lat

    private val elsewhere = NodePosition.Found(lat = 53.0, lon = 7.0, satellites = 8)

    private fun other(gateway: String) = reception(-70.0).copy(gatewayId = gateway)

    /** TC-PO-12 (a). */
    @Test
    fun aProvisionalPointSettlesOnTheNextFix() =
        onBed {
            start()
            move(1)
            pass((-200).milliseconds + 1.seconds - aMoment)
            fix()
            pass(300.milliseconds)
            receive(seconds = 1.9)
            assertEquals(PositionMethod.PROJECTED, stored().single().position?.method)
            assertEquals(emptyMap(), items())
            assertEquals(0, uploads.wakes)
            pass(800.milliseconds)
            fix()
            val settled = stored().single()
            assertEquals(PositionMethod.INTERPOLATED, settled.position?.method)
            assertEquals(52.0019, settled.lat(), 1e-9)
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
            assertEquals(1, uploads.wakes)
            assertEquals(settled, assertIs<SessionEvent.Changed>(events.last()).measurement)
            val track = events.filterIsInstance<SessionEvent.Moved>()
            val stored = stores.fixes.between(session.id, EpochNanos(0), clock.now())
            assertEquals(3, stored.size)
            assertEquals(stored, track.map { it.fix }, "the map draws what is stored")
            assertIs<SessionEvent.Stored>((events - track.toSet()).first())
        }

    /** TC-PO-12 (b). */
    @Test
    fun withoutAFixItSettlesAfterTwoSeconds() =
        onBed {
            start()
            fix()
            pass(500.milliseconds)
            receive(seconds = 0.4)
            pass(1.9.seconds)
            assertEquals(PositionMethod.PROJECTED, stored().single().position?.method)
            pass(0.2.seconds)
            assertEquals(PositionMethod.NEAREST, stored().single().position?.method)
            assertEquals(400, stored().single().positionAgeMs)
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
        }

    /** A fix that was measured before the uplink says nothing about the time after it. */
    @Test
    fun anEarlierFixSettlesNothing() =
        onBed {
            start()
            fix()
            pass(1.seconds)
            receive(seconds = 1.5)
            fix()
            assertEquals(PositionMethod.PROJECTED, stored().single().position?.method)
            pass(1.seconds)
            fix()
            assertEquals(PositionMethod.INTERPOLATED, stored().single().position?.method)
        }

    /** TC-PO-13. */
    @Test
    fun withoutAReceptionTimeTheArrivalCounts() =
        onBed {
            start()
            move(3)
            receive(seconds = null)
            receive(seconds = 8.0)
            receive(seconds = -20.0)
            stored().filter { it.receptionTime != at(-20) }.forEach {
                assertEquals(PositionMethod.ARRIVAL, it.position?.method)
                assertEquals(52.002, it.lat(), 1e-9)
                assertEquals(setOf(MeasurementFlag.TIME_AT_ARRIVAL), it.flags)
            }
            assertNull(stored().single { it.receptionTime == at(-20) }.position)
            assertEquals(mapOf(OutboxState.PENDING to 2L), items())
        }

    /** TC-PO-14: also when its place has left the memory. */
    @Test
    fun aLateUplinkLiesOnTheTrack() =
        onBed {
            start()
            move(900)
            listOf(600.5, 100.5).forEach { receive(it) }
            val (old, recent) = stored()
            assertEquals(
                listOf(52.1005, 52.6005),
                listOf(old, recent).map { it.lat() }.map {
                    (it * 1e4 + 0.5).toLong() /
                        1e4
                },
            )
            listOf(old, recent).forEach {
                assertEquals(PositionMethod.INTERPOLATED, it.position?.method)
                assertEquals(setOf(MeasurementFlag.LATE), it.flags)
            }
            assertEquals(2, diagnostics.counters.value.late)
            assertEquals(
                600_000 to 600_000,
                diagnostics.counters.value.delays
                    .run { percentile95Ms?.toInt() to 600_000 },
            )
        }

    /** A late uplink near the end of a gap does not wait for a fix that exists already. */
    @Test
    fun aLateUplinkBeforeAGapIsFinalAtOnce() =
        onBed {
            start()
            move(10)
            pass(60.seconds)
            move(700)
            receive(seconds = 12.0)
            assertEquals(PositionMethod.NEAREST, stored().single().position?.method)
            assertEquals(3000, stored().single().positionAgeMs)
        }

    /** TDS-10.5. */
    @Test
    fun aWrongClockDoesNotShiftPositions() =
        onBed {
            clock.offset = 1.hours
            start()
            move(5)
            receive(seconds = 3.5)
            val placed = stored().single()
            assertEquals(52.0035, placed.lat(), 1e-9)
            assertEquals(1500, placed.deliveryDelayMs)
            assertEquals(emptySet(), placed.flags)
        }

    /** TC-PO-16. */
    @Test
    fun aNodeWithGpsNeverTakesThePositionOfTheApp() =
        onBed {
            start(binding(profile = profile.copy(deviceIds = listOf("node-1", "node-2"))))
            move(3)
            receive(seconds = 2.0, nodePosition = elsewhere)
            val own = stored().single()
            assertEquals(listOf(53.0, 7.0), own.position?.run { listOf(lat, lon) })
            assertEquals(PositionMethod.NODE to PositionLabel.NODE, own.position?.run { method to source })
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
            val reasons = listOf(NoPositionReason.NO_FIX, NoPositionReason.NOT_DECODED, NoPositionReason.NO_FIELDS)
            reasons.forEachIndexed { i, reason ->
                receive(seconds = 2.1 + i / 10.0, nodePosition = NodePosition.Missing(reason))
            }
            val without = stored().drop(1)
            assertEquals(reasons, without.map { it.noPositionReason })
            assertTrue(without.all { it.position == null })
            assertEquals(mapOf(OutboxState.PENDING to 1L), items())
        }

    /** TC-PO-17. */
    @Test
    fun nodesOfBothKindsInOneSession() =
        onBed {
            start(binding(profile = profile.copy(deviceIds = listOf("node-1", "node-2"))))
            repeat(6) {
                move(1)
                receive(it + 0.5)
                receive(it + 0.6, device = "node-2", nodePosition = elsewhere.copy(lat = 53.0 + it))
            }
            move(1)
            pass(2.seconds)
            val (app, node) = stored().partition { it.device.devId == "node-1" }
            assertEquals((0..5).map { 52_000.5 + it }, app.map { (it.lat() * 1e4 + 0.5).toLong() / 10.0 })
            assertEquals((0..5).map { 53.0 + it }, node.map { it.lat() })
            assertEquals(setOf(PositionMethod.INTERPOLATED), app.map { it.position?.method }.toSet())
            assertEquals(7, stores.fixes.between(session.id, start, at(99)).size)
        }

    /** FDS-4.6. */
    @Test
    fun theFirstUplinksDecideTheMode() =
        onBed {
            val nodes = listOf("Node-1", "node-2", "node-3")
            val fixed = profile.withMode("node-3", NodeMode(PositionMode.APP, setByUser = true))
            start(binding(profile = fixed.copy(deviceIds = nodes)))
            fix()
            // The topic may write the name with other capitals than the profile
            receive(seconds = 0.0, nodePosition = NodePosition.Missing(NoPositionReason.NO_FIELDS))
            receive(seconds = 0.0, device = "node-3", nodePosition = elsewhere)
            assertTrue(events.none { it is SessionEvent.SendsPosition })
            receive(seconds = 0.0, nodePosition = elsewhere)
            receive(seconds = 0.0, nodePosition = elsewhere)
            receive(seconds = 0.0, device = "node-2", nodePosition = elsewhere)
            val news = events.filterIsInstance<SessionEvent.SendsPosition>()
            assertEquals(listOf(SessionEvent.SendsPosition(session.id, profile.id, "node-1")), news)
            val expected =
                mapOf(
                    "node-3" to NodeMode(PositionMode.APP, setByUser = true),
                    "Node-1" to NodeMode(PositionMode.NODE, setByUser = false),
                    "node-2" to NodeMode(PositionMode.NODE, setByUser = false),
                )
            assertEquals(expected, storedProfile().positionModes)
            val atTheApp = stored().filter { it.position?.lat == 52.0 }.mapNotNull { it.device.devId }
            assertEquals(listOf("node-1", "node-3"), atTheApp.sorted())
        }

    /** The mode counts from the next uplink on, also when that is there already. */
    @Test
    fun theModeChangesOnce() =
        onBed {
            start()
            receive(seconds = 0.0, nodePosition = NodePosition.Missing(NoPositionReason.NO_FIELDS))
            repeat(2) {
                val uplink = uplink(nodePosition = elsewhere, receptionTime = at(0.1))
                link.deliver(adapter.message("node-1", ParseResult.Parsed(uplink), clock.now()))
            }
            pass(aMoment)
            assertEquals(3, stored().size)
            assertEquals(1, events.count { it is SessionEvent.SendsPosition })
        }

    /** TC-IN-14. */
    @Test
    fun copiesOfAnUplinkAreJoinedWhenTheUserWantsThat() =
        onBed {
            settings = SessionSettings(mergeDuplicates = true)
            start()
            fix()
            receive(seconds = 0.0, fCnt = 7)
            receive(seconds = 1.0, fCnt = 7, receptions = listOf(reception(-90.0), other("gw-2")))
            // What is added stays when the point settles
            pass(3.seconds)
            val joined = stored().single()
            assertEquals(listOf("eui-b827ebfffe123456", "gw-2"), joined.receptions.map { it.gatewayId })
            assertEquals(Dbm(-70.0), joined.bestLevel)
            assertEquals(PositionMethod.NEAREST, joined.position?.method)
            assertEquals(joined, assertIs<SessionEvent.Changed>(events.last()).measurement)
            assertEquals(listOf(1L, 1L), stores.measurements.gateways().map { it.receptions })
            // More than 30 s apart, or another counter: something else
            receive(seconds = 31.0, fCnt = 7)
            receive(seconds = 1.0, fCnt = 8)
            receive(seconds = 1.0, fCnt = null)
            receive(seconds = 1.0, fCnt = null)
            assertEquals(5, stored().size)
            assertTrue(stored().none { MeasurementFlag.DUPLICATE in it.flags })
        }

    /** TC-IN-14: the point that settled stays where it is. */
    @Test
    fun aCopyJoinsAPointThatHasSettled() =
        onBed {
            settings = SessionSettings(mergeDuplicates = true)
            start()
            fix()
            receive(seconds = 0.5, fCnt = 7)
            pass(3.seconds)
            receive(seconds = 1.0, fCnt = 7, receptions = listOf(other("gw-2")))
            val joined = assertIs<SessionEvent.Changed>(events.last()).measurement
            assertEquals(PositionMethod.NEAREST, joined.position?.method)
            assertEquals(2, joined.receptions.size)
            assertEquals(joined, stored().single())
        }

    /** TC-IN-14. */
    @Test
    fun copiesOfAnUplinkAreMarkedOtherwise() =
        onBed {
            start()
            fix()
            receive(seconds = 0.0, fCnt = 7)
            receive(seconds = 0.1, fCnt = 7)
            settings = SessionSettings(mergeDuplicates = true)
            pass(3.seconds)
            stores.outbox.nextBatch(TargetId.CUSTOM, 9).also { assertEquals(2, it.size) }
            receive(seconds = 0.2, fCnt = 7, receptions = listOf(other("gw-3")))
            assertEquals(listOf(false, true, true), stored().map { MeasurementFlag.DUPLICATE in it.flags })
            val copy = events.filterIsInstance<SessionEvent.Changed>().last().measurement
            assertEquals(setOf(MeasurementFlag.DUPLICATE), copy.flags)
        }

    /** TC-IN-16. */
    @Test
    fun aFullQueueDropsTheOldestAndCountsThem() =
        onBed {
            start()
            val gate = CompletableDeferred<Unit>()
            memory.beforeWrite = { gate.await() }
            receive(seconds = 0.0)
            repeat(1500) { receive(seconds = it / 1000.0 + 1) }
            assertEquals(500 to 1000, diagnostics.counters.value.run { dropped.toInt() to queueDepth })
            gate.complete(Unit)
            pass(aMoment)
            assertEquals(listOf(at(0)) + (500..<1500).map { at(it / 1000.0 + 1) }, stored().map { it.receptionTime })
            assertEquals(
                Triple(1501L, 500L, 0),
                diagnostics.counters.value.run { Triple(messages, dropped, queueDepth) },
            )
            assertEquals(1, log().count { it == "QUEUE Messages dropped: 500" })
        }

    /** FDS-1.7, FDS-3.4; with real messages in `SessionOnDatabaseTest`. */
    @Test
    fun whatIsNoUplinkIsCountedOnly() =
        onBed {
            start()
            receive(seconds = 0.0, device = "neighbour")
            deliver(ParseResult.Ignored(IgnoreReason.NO_UPLINK))
            repeat(3) { deliver(ParseResult.Error(ParseError.NOT_JSON, "sample $it"), device = null) }
            assertEquals(3, diagnostics.counters.value.parseErrorsInARow)
            link.deliver(RawMessage("node-1", ByteArray(70_000) { '"'.code.toByte() }, clock.now()))
            pass(aMoment)
            assertEquals(
                ParseError.TOO_LARGE,
                diagnostics.samples.value
                    .last()
                    .reason,
            )
            assertTrue(
                diagnostics.samples.value
                    .last()
                    .text.length <= 4096,
            )
            val odd = ParseResult.Parsed(uplink(), malformed = listOf("rx_metadata[0].snr"))
            repeat(2) { deliver(odd) }
            val counted = diagnostics.counters.value
            assertEquals(listOf(8L, 1L, 1L, 4L), counted.run { listOf(messages, notMapped, ignored, parseErrors) })
            assertEquals(0, counted.parseErrorsInARow)
            // For a bug report: not those of other nodes, but also one whose node is unknown
            assertEquals(setOf("node-1", null), diagnostics.messages().map { it.topic }.toSet())
            assertEquals(2, stored().size)
            assertEquals(1, log().count { it == "PARSE_ERROR Left out: rx_metadata[0].snr" })
        }

    /** Once for a measurement, whether its position is final at once or later. */
    @Test
    fun countsWhatIsWithheldWhenItsItemsAreMade() =
        onBed {
            fun count() =
                diagnostics.counters.value.withheld[TargetId.CUSTOM]
                    ?.get(WithheldReason.SATELLITES) ?: 0
            val check = CheckResult.Withheld(1, WithheldReason.SATELLITES, "3")
            val withholds =
                binding().copy(
                    outbox = { measurement, _ ->
                        val item = OutboxItem(measurement.id, TargetId.CUSTOM, OutboxState.WITHHELD, start)
                        listOf(item.copy(checkResult = check))
                    },
                )
            start(withholds)
            move(10)
            receive(seconds = 5.0)
            assertEquals(1, count())
            pass(500.milliseconds)
            receive(seconds = 10.4)
            assertEquals(1, count())
            pass(3.seconds)
            assertEquals(2, count())
        }

    /** A profile changes while the session runs (FDS-1.1). */
    @Test
    fun anAddedNodeCountsFromItsNextUplink() =
        onBed {
            start()
            receive(seconds = 0.0, device = "node-9")
            stores.profiles.update(profile.id) { it.copy(deviceIds = it.deviceIds + "node-9") }
            pass(aMoment)
            receive(seconds = 0.1, device = "node-9")
            assertEquals(listOf<EpochNanos?>(at(0.1)), stored().map { it.receptionTime })
        }
}
