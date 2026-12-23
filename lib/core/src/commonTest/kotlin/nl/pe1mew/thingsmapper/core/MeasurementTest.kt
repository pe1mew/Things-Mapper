// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeasurementTest {
    /** TC-RU-02. */
    @Test
    fun takesTheBestLevelOverItsReceptions() {
        val receptions = listOf(reception(-80.0, snr = -15.0), reception(-90.0, snr = 5.0), reception(rssi = null))
        assertEquals(Dbm(-90.0), measurement(uplink(receptions)).bestLevel)
    }

    /** TC-RU-02. */
    @Test
    fun isPacketBrokerOnlyWhenEveryReceptionIs() {
        val own = reception(-90.0)
        val forwarded = reception(-95.0, viaPacketBroker = true)
        assertTrue(measurement(uplink(listOf(forwarded, forwarded))).pbOnly)
        assertFalse(measurement(uplink(listOf(forwarded, own))).pbOnly)
    }

    /** TC-RU-05. */
    @Test
    fun isKeptWithoutAPosition() {
        val placement = Placement.onTrack(start, at(1), track = emptyList())
        val measurement = measurement(placement = placement)
        assertNull(measurement.position)
        assertNull(measurement.positionAgeMs)
        assertEquals(1000, measurement.deliveryDelayMs)
        assertEquals(42, measurement.fCnt)
    }

    /** TC-RU-06. */
    @Test
    fun carriesTheExperimentOfItsSession() {
        assertEquals("hill", measurement(session = session(experiment = "hill")).experiment)
        assertNull(measurement().experiment)
    }

    @Test
    fun theDefaultExperimentHoldsTheInstallationId() {
        assertEquals("experiment_a1b2c3", defaultExperimentName(InstallationId("a1b2c3")))
        assertFailsWith<IllegalArgumentException> { InstallationId(" ") }
    }

    /** TC-RU-09. */
    @Test
    fun withoutAGatewayIsBlackAndNoPacketBrokerRing() {
        val placement = Placement.onTrack(start, at(1), listOf(fix(0.0)))
        val measurement = measurement(uplink(receptions = emptyList()), placement)
        assertEquals(emptyList(), measurement.receptions)
        assertEquals(LevelClass.UNKNOWN, LevelClass.of(measurement.bestLevel))
        assertFalse(measurement.pbOnly)
        assertEquals(52.0, measurement.position?.lat)
    }

    @Test
    fun joinsTheFlagsOfUplinkAndPlacement() {
        val placement = Placement.onTrack(receptionTime = null, arrival = start, track = emptyList())
        assertEquals(
            setOf(MeasurementFlag.TIME_AT_ARRIVAL, MeasurementFlag.TIME_ESTIMATED),
            measurement(uplink().copy(timeEstimated = true), placement).flags,
        )
    }
}
