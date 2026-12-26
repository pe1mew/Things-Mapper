// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.CueSettings
import nl.pe1mew.thingsmapper.testing.ScriptedCue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The switches of TC-AL-01. */
@OptIn(ExperimentalTestApi::class)
class AlertsPageTest : MapperOnScreen() {
    override val cue = ScriptedCue()

    /** Who switches one on hears and feels what it is. */
    @Test
    fun aSwitchLetsHearWhatItDoes() =
        onScreen(size = DpSize(1000.dp, 900.dp)) {
            click("Settings")
            click("Alerts and sounds")
            await("For each packet")
            onAllNodes(isToggleable())[0].performClick()
            waitUntil(timeoutMillis = 10_000) { cue.sounds == 1 }
            onAllNodes(isToggleable())[1].performClick()
            waitUntil(timeoutMillis = 10_000) { cue.vibrations == 1 }
            assertTrue(settings.observe(CueSettings.sound).value && settings.observe(CueSettings.vibration).value)
            press("Back")
            await("sound · vibration")
            click("Alerts and sounds")
            onAllNodes(isToggleable())[0].performClick()
            waitUntil(timeoutMillis = 10_000) { !settings.observe(CueSettings.sound).value }
            assertEquals(1, cue.sounds)
        }
}

/** A computer has no sound yet, so it has no switch for it either. */
@OptIn(ExperimentalTestApi::class)
class NoAlertsPageTest : MapperOnScreen() {
    @Test
    fun aComputerHasNoSuchPage() =
        onScreen(size = DpSize(1000.dp, 900.dp)) {
            click("Settings")
            await("Display")
            assertFalse(has("Alerts and sounds"))
        }
}
