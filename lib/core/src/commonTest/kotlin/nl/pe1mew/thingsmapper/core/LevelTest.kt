// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LevelTest {
    @Test
    fun negativeSnrLowersTheLevel() {
        assertEquals(Dbm(-127.5), Level.of(Dbm(-120.0), Db(-7.5)))
    }

    @Test
    fun snrOfZeroOrMoreIsIgnored() {
        assertEquals(Dbm(-100.0), Level.of(Dbm(-100.0), Db(0.0)))
        assertEquals(Dbm(-100.0), Level.of(Dbm(-100.0), Db(9.5)))
    }

    @Test
    fun withoutSnrTheLevelIsTheRssi() {
        assertEquals(Dbm(-100.0), Level.of(Dbm(-100.0), null))
    }

    @Test
    fun withoutRssiThereIsNoLevel() {
        assertNull(Level.of(null, Db(-7.5)))
    }
}
