// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-RU-01. */
class LevelClassTest {
    @Test
    fun everyBoundaryBelongsToTheWeakerClass() {
        val expected =
            listOf(
                -99.9 to LevelClass.RED,
                -100.0 to LevelClass.ORANGE,
                -104.9 to LevelClass.ORANGE,
                -105.0 to LevelClass.YELLOW,
                -110.0 to LevelClass.GREEN,
                -115.0 to LevelClass.CYAN,
                -120.0 to LevelClass.BLUE,
                -139.9 to LevelClass.BLUE,
                -140.0 to LevelClass.UNKNOWN,
            )
        expected.forEach { (level, legend) -> assertEquals(legend, LevelClass.of(Dbm(level)), "$level dBm") }
    }

    @Test
    fun withoutALevelTheClassIsUnknownAndBlack() {
        assertEquals(LevelClass.UNKNOWN, LevelClass.of(null))
        assertEquals(LevelClass.UNKNOWN, LevelClass.of(Dbm(Double.NaN)))
        assertEquals(0x000000, LevelClass.UNKNOWN.rgb)
    }
}
