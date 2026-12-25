// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.datetime.TimeZone
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.map.FollowMode
import nl.pe1mew.thingsmapper.testing.exampleFix
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.exampleTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The words and numbers beside the map (04 GUI design, SCR-20 and SCR-30). */
class LiveViewTest {
    @Test
    fun theBestOfEachIsNotAlwaysOfOneGateway() {
        val near = exampleReception("gw-1").copy(rssi = Dbm(-97.0), snr = Db(2.0))
        val far = exampleReception("gw-2").copy(rssi = Dbm(-110.0), snr = Db(7.5))
        val last = exampleMeasurement(receptions = listOf(near, far, near.copy(antennaIndex = 2)))
        assertEquals(-97.0 to 7.5, last.bestRssi to last.bestSnr)
        assertEquals(2, last.gateways)
        assertNull(exampleMeasurement(receptions = emptyList()).bestRssi)
    }

    @Test
    fun aPacketIsToldAsFarAsItIsKnown() {
        val last = exampleMeasurement()
        assertEquals("node-1 · FCnt 4000000000 · 868.1 MHz · SF12", last.words()?.shown)
        assertEquals("node-1 · FCnt 4000000000 · 868,1 MHz · SF12", last.words()?.shownIn("nl"))
        val bare = last.copy(device = DeviceIds(null, null, null), fCnt = null, radio = RadioParams())
        assertNull(bare.words())
    }

    @Test
    fun uploadsAreCountedOverAllTargets() {
        val summary = SessionSummary(exampleSession(), 9, 9, 9, emptyMap())
        assertNull(summary.uploadWords())
        val none = summary.copy(uploads = mapOf(TargetId.CUSTOM to mapOf(OutboxState.PENDING to 2L)))
        assertEquals("0 sent · 2 waiting", none.uploadWords()?.shown)
        val both =
            mapOf(
                TargetId.CUSTOM to mapOf(OutboxState.DONE to 100L, OutboxState.IN_FLIGHT to 1L),
                TargetId.TTNMAPPER to
                    mapOf(OutboxState.DONE to 21L, OutboxState.PENDING to 1L, OutboxState.WITHHELD to 2L),
            )
        assertEquals("121 sent · 2 waiting · 2 withheld", summary.copy(uploads = both).uploadWords()?.shown)
        assertEquals("1 packet", packets(1).shown)
        assertEquals("0 packets", packets(0).shown)
    }

    @Test
    fun aPositionInWords() {
        val fix = exampleFix(0)
        assertEquals("52.00000, -5.12345", fix.coordinates().shownIn("nl"))
        assertEquals("0.00000, 0.00000", fix.copy(lat = -0.000001, lon = 0.0).coordinates().shown)
        assertEquals("4 m · 11 sat", fix.quality().shown)
        assertEquals("accuracy unknown", fix.copy(accuracyM = null, satellites = null).quality().shown)
        assertEquals("50 km/h · 272°", fix.movement()?.shown)
        assertNull(fix.copy(speed = null, bearing = null).movement())
        assertEquals("GNSS receiver", fix.source.words().shown)
        assertEquals("fixed position", PositionLabel.MANUAL.words().shown)
    }

    @Test
    fun theExactTimeHasTwoDigits() {
        assertEquals("16:13:20", exactTime(exampleTime(0), TimeZone.of("Europe/Amsterdam")).shown)
        assertEquals("00:00:05", exactTime(exampleTime(35_205), TimeZone.UTC).shown)
    }

    /** REQ-F-066. */
    @Test
    fun theLegendHasTheBoundsOfTheClasses() {
        val shown = listOf("> −100 dBm", "> −105", "> −110", "> −115", "> −120", "> −140", "≤ −140, unknown")
        assertEquals(shown, LevelClass.entries.map { it.words().shown })
    }

    /** FDS-8.4. */
    @Test
    fun whatTheMapFollowsDependsOnTheNodes() {
        assertEquals(FollowMode.POSITION, null.followMode())
        assertEquals(FollowMode.POSITION, van.followMode())
        assertEquals(FollowMode.NEWEST_POINT, van.withOwnPosition("node-1").followMode())
        val two = van.copy(deviceIds = listOf("node-1", "node-2"))
        assertEquals(FollowMode.POSITION, two.withOwnPosition("node-1").followMode())
        assertEquals(
            FollowMode.NEWEST_POINT_OUTSIDE,
            two.withOwnPosition("node-1").withOwnPosition("node-2").followMode(),
        )
    }
}
