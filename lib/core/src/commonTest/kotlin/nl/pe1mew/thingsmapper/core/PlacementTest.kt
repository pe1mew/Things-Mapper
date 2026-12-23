// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class PlacementTest {
    private val speed = 100 / 3.6
    private val metresPerDegree = 6_371_008.8 * PI / 180

    /** Drives north-east at 100 km/h from 52° N 6° E. */
    private fun drive(seconds: Double): Fix {
        val metres = speed * seconds * cos(PI / 4)
        return fix(
            seconds,
            lat = 52.0 + metres / metresPerDegree,
            lon = 6.0 + metres / (metresPerDegree * cos(52 * PI / 180)),
        ).copy(speed = speed, bearing = 45.0, hdop = 1.0, satellites = 9)
    }

    private fun offM(
        position: Position?,
        truth: Fix,
    ) = assertNotNull(position).let { distanceM(it.lat, it.lon, truth.lat, truth.lon) }

    /** TC-PO-01: the window counts from the reception time. */
    @Test
    fun onlyAFreshFixCounts() {
        val fresh = Placement.onTrack(at(5), at(6), listOf(fix(0.0)), settle = true)
        assertEquals(PositionMethod.NEAREST, fresh.position?.method)
        assertEquals(5000, fresh.positionAgeMs)
        val stale = Placement.onTrack(at(15), at(16), listOf(fix(0.0)))
        assertNull(stale.position)
        assertNull(stale.positionAgeMs)
    }

    /** TC-PO-10. */
    @Test
    fun liesWhereTheSurveyorWasAtTheReception() {
        val track = List(6) { drive(it.toDouble()) }
        val placement = Placement.onTrack(at(1.4), at(4.4), track)
        assertEquals(PositionMethod.INTERPOLATED, placement.position?.method)
        assertTrue(offM(placement.position, drive(1.4)) < 0.5)
        assertEquals(at(1.4), placement.position?.fixTime)
        assertEquals(400, placement.positionAgeMs)
        assertEquals(3000, placement.deliveryDelayMs)
        assertFalse(placement.isProvisional)
    }

    /** TC-PO-10. */
    @Test
    fun takesTheWorseQualityOfBothFixes() {
        val before = drive(0.0).copy(accuracyM = 4.0, hdop = 6.0, satellites = 9, alt = 10.0)
        val after =
            drive(1.0).copy(accuracyM = 16.0, hdop = 1.0, satellites = 3, alt = 20.0, source = PositionLabel.CAR)
        val position = PositionAt.interpolate(before, after, at(0.75))
        assertEquals(16.0, position.accuracyM)
        assertEquals(6.0, position.hdop)
        assertEquals(3, position.satellites)
        assertEquals(17.5, position.alt)
        assertEquals(PositionLabel.CAR, position.source)
        val halfKnown = PositionAt.interpolate(before, after.copy(accuracyM = null, alt = null), at(0.75))
        assertEquals(4.0, halfKnown.accuracyM)
        assertEquals(10.0, halfKnown.alt)
    }

    /** TC-PO-10: between fixes further apart the path is unknown. */
    @Test
    fun takesTheNearestFixAcrossAGap() {
        val track = listOf(drive(0.0), drive(5.0))
        val placement = Placement.onTrack(at(3), at(6), track)
        assertEquals(PositionMethod.NEAREST, placement.position?.method)
        assertEquals(at(5), placement.position?.fixTime)
        assertEquals(2000, placement.positionAgeMs)
        val close = Placement.onTrack(at(1), at(6), listOf(drive(0.0), drive(2.0)))
        assertEquals(PositionMethod.INTERPOLATED, close.position?.method)
    }

    /** TC-PO-13. */
    @Test
    fun withoutAUsableReceptionTimeTheArrivalCounts() {
        val track = listOf(drive(0.0), drive(1.0))
        listOf(null, at(7)).forEach { receptionTime ->
            val placement = Placement.onTrack(receptionTime, at(2), track)
            assertEquals(PositionMethod.ARRIVAL, placement.position?.method)
            assertEquals(at(1), placement.position?.fixTime)
            assertEquals(1000, placement.positionAgeMs)
            assertEquals(setOf(MeasurementFlag.TIME_AT_ARRIVAL), placement.flags)
            assertNull(placement.deliveryDelayMs)
        }
    }

    /** TC-PO-13. */
    @Test
    fun beforeTheFirstFixThereIsNoPosition() {
        assertNull(Placement.onTrack(at(-20), at(1), listOf(drive(0.0), drive(1.0))).position)
    }

    @Test
    fun aNetworkClockSlightlyAheadIsUsable() {
        val placement = Placement.onTrack(at(2), at(0), listOf(drive(1.5), drive(2.5)))
        assertEquals(PositionMethod.INTERPOLATED, placement.position?.method)
        assertEquals(-2000, placement.deliveryDelayMs)
    }

    @Test
    fun isProvisionalUntilTheNextFix() {
        val early = Placement.onTrack(at(1.6), at(1.8), listOf(drive(0.0), drive(1.0)))
        assertTrue(early.isProvisional)
        assertTrue(offM(early.position, drive(1.6)) < 0.5)
        val settled = Placement.onTrack(at(1.6), at(1.8), listOf(drive(0.0), drive(1.0), drive(2.0)))
        assertEquals(PositionMethod.INTERPOLATED, settled.position?.method)
    }

    @Test
    fun projectsAtMostTwoSeconds() {
        val position = PositionAt.project(drive(0.0), at(8))
        assertTrue(offM(position, drive(2.0)) < 0.5)
        assertEquals(at(2), position.fixTime)
        val standing = PositionAt.project(fix(0.0), at(8))
        assertEquals(52.0, standing.lat)
        assertEquals(start, standing.fixTime)
    }

    @Test
    fun crossesThe180thMeridianTheShortWay() {
        val position = PositionAt.interpolate(fix(0.0, lon = 179.9), fix(1.0, lon = -179.9), at(0.75))
        assertEquals(-179.95, position.lon, absoluteTolerance = 1e-9)
        val eastward = fix(0.0, lat = 0.0, lon = 179.9999).copy(speed = 30.0, bearing = 90.0)
        val projected = PositionAt.project(eastward, at(2))
        assertTrue(projected.lon < -179.99)
    }

    @Test
    fun aTimeOutsideTheTwoFixesIsNotInterpolated() {
        assertFailsWith<IllegalArgumentException> { PositionAt.interpolate(fix(0.0), fix(1.0), at(2)) }
        assertEquals(52.0, PositionAt.interpolate(fix(1.0), fix(1.0), at(1)).lat)
    }

    @Test
    fun isLateBeyondTheLiveThreshold() {
        assertEquals(emptySet(), Placement.onTrack(start, at(10), emptyList()).flags)
        assertEquals(setOf(MeasurementFlag.LATE), Placement.onTrack(start, at(10.1), emptyList()).flags)
    }

    @Test
    fun aNodeWithGpsHasThePlaceItSends() {
        val sent = NodePosition.Found(52.5, 6.5, alt = 12.0, hdop = 1.2, satellites = 7)
        val placement = Placement.byNode(uplink(nodePosition = sent), at(11))
        val position = assertNotNull(placement.position)
        assertEquals(52.5, position.lat)
        assertEquals(PositionMethod.NODE, position.method)
        assertEquals("node", position.source.label)
        assertEquals(start, position.fixTime)
        assertNull(placement.positionAgeMs)
        assertEquals(setOf(MeasurementFlag.LATE), placement.flags)
    }

    @Test
    fun aNodeWithoutAFixHasNoPlaceButAReason() {
        val silent = uplink(nodePosition = NodePosition.Missing(NoPositionReason.NO_FIX), receptionTime = null)
        val placement = Placement.byNode(silent, at(1))
        assertNull(placement.position)
        assertEquals(NoPositionReason.NO_FIX, placement.noPositionReason)
        assertNull(placement.deliveryDelayMs)
    }

    @Test
    fun settingsStayWithinTheirRange() {
        assertFailsWith<IllegalArgumentException> { PositionSettings(freshnessWindow = 31.seconds) }
        assertFailsWith<IllegalArgumentException> { PositionSettings(liveThreshold = 4.seconds) }
    }
}
