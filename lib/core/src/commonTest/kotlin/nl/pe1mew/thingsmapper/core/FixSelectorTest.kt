// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FixSelectorTest {
    private fun chosen(
        now: Double,
        vararg candidates: Fix,
    ) = FixSelector.choose(candidates.toList(), at(now), window)

    /** TC-PO-02. */
    @Test
    fun aCoarseFixWaitsUntilThePreciseOneHasExpired() {
        val gps = fix(0.0, accuracyM = 4.0)
        val network = fix(2.0, accuracyM = 800.0, source = PositionLabel.NETWORK)
        assertEquals(gps, chosen(2.0, gps, network))
        assertEquals(gps, chosen(10.0, gps, network))
        assertEquals(network, chosen(10.1, gps, network))
    }

    /** TC-PO-02. */
    @Test
    fun theOrdinaryVariationIsTakenAtOnce() {
        val a = fix(0.0, accuracyM = 4.0)
        val b = fix(1.0, accuracyM = 5.0)
        val c = fix(2.0, accuracyM = 11.0)
        val d = fix(3.0, accuracyM = 13.0)
        assertEquals(b, chosen(1.0, a, b))
        assertEquals(c, chosen(2.0, a, b, c))
        assertEquals(c, chosen(3.0, a, b, c, d))
        assertEquals(d, chosen(10.5, a, b, c, d))
    }

    /** TC-PO-03. */
    @Test
    fun ofFixesWithTheSameTimeTheSourceDecides() {
        val manual = fix(0.0, source = PositionLabel.MANUAL)
        val nmea = fix(0.0, source = PositionLabel.NMEA)
        assertEquals(nmea, chosen(0.0, manual, nmea))
        assertEquals(nmea, chosen(0.0, nmea, manual))
    }

    @Test
    fun aFixedPositionHasNoAccuracyAndIsTaken() {
        val manual = fix(1.0, accuracyM = null, source = PositionLabel.MANUAL)
        assertEquals(manual, chosen(1.0, manual))
    }

    @Test
    fun anExpiredFixIsNoFix() {
        assertNull(chosen(10.1, fix(0.0)))
        assertNull(chosen(0.0))
    }
}
