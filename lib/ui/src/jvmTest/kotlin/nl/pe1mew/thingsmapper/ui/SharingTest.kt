// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.ProfileReading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The share sheet of a phone: TC-PR-07 and TC-DS-02. */
@OptIn(ExperimentalTestApi::class)
class SharingTest : MapperOnScreen() {
    override val canShare = true
    private val desk = DpSize(1000.dp, 900.dp)

    private fun keyOf(text: String) = assertIs<ProfileReading.Found>(app.profiles.read(text)).secret?.reveal()

    private fun ComposeUiTest.export() {
        press("More actions for Van")
        click("Export")
        await("Export Van")
    }

    @Test
    fun aProfileGoesWithoutItsKeyUnlessAsked() {
        prepare(van.copy(applicationId = "my-app"))
        onScreen(size = desk) {
            click("Profiles")
            awaitNamed("More actions for Van")
            export()
            click("Share")
            awaitGone("Save as a file")
            export()
            onNode(isToggleable() and hasText("Include key")).assertIsOff().performClick()
            click("Include")
            click("Share")
            awaitGone("Save as a file")
        }
        assertEquals(List(2) { "thingsmapper-van.json" }, shared.map { it.first })
        assertEquals(listOf(null, "a-long-key"), shared.map { keyOf(it.second) })
        assertTrue(written.isEmpty())
    }

    @Test
    fun aReportThatCannotBeSharedCanStillBeSaved() {
        prepare()
        onScreen(size = desk) {
            click("Diagnostics")
            click("Export bug report")
            isOffered = false
            click("Share")
            await("The file could not be shared.")
            isOffered = true
            click("Share")
            awaitGone("Save as a file")
            assertEquals("report.txt, events.log", shared.single().second)
            click("Export bug report")
            click("Save as a file")
            awaitGone("Save as a file")
        }
        assertEquals(1, packed.size)
    }
}
