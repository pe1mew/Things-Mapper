// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GatewayTest {
    private val tower = GatewayLocation(52.0, 6.0)
    private val nullIsland = GatewayLocation(0.5, -0.5)

    /** TC-RU-03. */
    @Test
    fun recognisesImpossibleLocations() {
        val invalid =
            listOf(
                nullIsland,
                GatewayLocation(91.0, 6.0),
                GatewayLocation(52.0, 181.0),
                GatewayLocation(Double.NaN, 6.0),
            )
        invalid.forEach { assertFalse(it.isValid, "$it") }
        // One coordinate near zero is a real place: Greenwich, or the equator
        val valid =
            listOf(
                tower,
                GatewayLocation(51.5, 0.0),
                GatewayLocation(0.3, 32.6),
                GatewayLocation(-90.0, -180.0),
            )
        valid.forEach { assertTrue(it.isValid, "$it") }
    }

    /** TC-RU-04. */
    @Test
    fun countsReceptionsAndKeepsTheBestLevel() {
        val gateway =
            Gateway
                .of(reception(-100.0), start)
                .updatedBy(reception(-80.0), at(5))
                .updatedBy(reception(rssi = null), at(3))
        assertEquals(3, gateway.receptions)
        assertEquals(Dbm(-80.0), gateway.bestLevel)
        assertEquals(start, gateway.firstSeen)
        assertEquals(at(5), gateway.lastSeen)
    }

    /** TC-RU-04: one degree of latitude is 111 km, so 0.001° is 111 m. */
    @Test
    fun isMovedWhenItsPlaceChangesByMoreThan100Metres() {
        val gateway = Gateway.of(reception(-90.0, location = tower), start)
        val near = gateway.updatedBy(reception(-90.0, location = GatewayLocation(52.0008, 6.0)), at(1))
        assertFalse(near.moved)
        assertEquals(52.0008, near.location?.lat)
        val far = gateway.updatedBy(reception(-90.0, location = GatewayLocation(52.001, 6.0)), at(1))
        assertTrue(far.moved)
        assertTrue(far.updatedBy(reception(-90.0), at(2)).moved)
    }

    @Test
    fun anInvalidLocationNeverReplacesAValidOne() {
        val known = Gateway.of(reception(-90.0, location = tower), start)
        assertEquals(tower, known.updatedBy(reception(-90.0, location = nullIsland), at(1)).location)
        val unknown = Gateway.of(reception(-90.0), start).updatedBy(reception(-90.0, location = nullIsland), at(1))
        assertEquals(nullIsland, unknown.location)
        val found = unknown.updatedBy(reception(-90.0, location = tower), at(2))
        assertEquals(tower, found.location)
        assertFalse(found.moved)
    }
}
