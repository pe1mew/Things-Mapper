// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The switch for the position from the mobile network, and what the map does with it (TC-PO-22). */
@OptIn(ExperimentalTestApi::class)
class ApproximateTest : MapperOnScreen() {
    private val around = ScriptedPositionSource()
    private val gps =
        ScriptedReceivers(hasPorts = false, PositionLabel.GPS, "gps-fake").also { it.about = around }
    override val ofThePhone = listOf(gps)
    private val window = DpSize(1000.dp, 1500.dp)
    private val title = "Approximate position while GPS is searching"

    private fun choose(source: String) = runBlocking { settings.set(ReceiverSettings.source, source) }

    private fun ComposeUiTest.awaitAround(status: SourceStatus) =
        waitUntil(timeoutMillis = 15_000) { around.status.value == status }

    /** Whether the address of a tile ends in one that has 5 degrees east on it or beside it, at the zoom of a town. */
    private fun isNearby(tile: String): Boolean {
        val (zoom, x) =
            tile
                .substringBeforeLast('/')
                .split('/')
                .takeLast(2)
                .map { it.toInt() }
        return zoom >= 10 && abs(x - 185.0 / 360 * (1 shl zoom)) < 2
    }

    @Test
    fun theUserSwitchesItOnAndTheMapUsesIt() {
        choose("gps-fake")
        onScreen(size = window) {
            click("Settings")
            click("Mapping")
            await("may receive data for it.")
            onNodeWithText(title).assertIsOff().performClick()
            waitUntil(timeoutMillis = 10_000) { settings.observe(ReceiverSettings.approximate).value }
            mainClock.advanceTimeBy(10_000)
            assertEquals(0, around.starts, "the map does not show")
            click("Map")
            awaitAround(SourceStatus.Running)
            around.fixes.tryEmit(Fix(clock.now(), 52.0, 5.0, PositionLabel.NETWORK, accuracyM = 800.0))
            // The map goes there, and nothing else in the app takes it for a position
            waitUntil(timeoutMillis = 10_000) { asked.any(::isNearby) }
            assertEquals(PositionState.Searching, app.position.state.value)
            click("Settings")
            awaitAround(SourceStatus.Stopped)
        }
    }

    @Test
    fun aReceiverOnAPortHasNoSuchSwitch() {
        choose("position-fake")
        onScreen(size = window) {
            click("Settings")
            click("Mapping")
            await("Fixed position")
            assertFalse(has(title))
        }
    }

    @Test
    fun thePrivacyPageTellsIt() =
        onScreen(size = window) {
            click("Settings")
            click("About")
            click("Privacy")
            await("Your measurements never use this position.")
            assertTrue(has(title))
        }
}
