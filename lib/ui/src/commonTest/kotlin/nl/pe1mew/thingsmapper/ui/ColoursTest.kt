// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.Theme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** TC-CX-02 for the tokens (04 GUI design, sections 2.1 and 8). */
class ColoursTest {
    private fun contrast(
        one: Color,
        other: Color,
    ): Double {
        val (light, dark) = listOf(one.luminance(), other.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    @Test
    fun textAndIconsStandOutInBothThemes() {
        for (colours in listOf(Colours.LIGHT, Colours.DARK)) {
            val name = if (colours.isDark) "dark" else "light"
            for (ground in listOf(colours.surface, colours.card)) {
                val texts =
                    with(colours) { listOf(onSurface, onSurfaceVariant, primary, okText, warnText, error, off) }
                texts.forEach { assertTrue(contrast(it, ground) >= 4.5, "$name, text $it: ${contrast(it, ground)}") }
                for (tone in Tone.entries) {
                    val contrast = contrast(colours.of(tone), ground)
                    assertTrue(contrast >= 3.0, "$name, $tone: $contrast")
                }
            }
            assertTrue(contrast(colours.onPrimary, colours.primary) >= 4.5, name)
            assertTrue(contrast(colours.onStop, colours.stop) >= 4.5, name)
        }
    }

    @Test
    fun theLevelsHaveTheColoursOfTheLegend() {
        val legend = listOf(0xFFFF0000, 0xFFFF7F00, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFF000000)
        assertEquals(legend.map { Color(it) }, LevelClass.entries.map { it.colour })
    }

    @Test
    fun onlyAutoFollowsTheSystem() {
        for (system in listOf(false, true)) {
            assertEquals(listOf(false, true, system), Theme.entries.map { it.isDark(system) })
        }
    }
}
