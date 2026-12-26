// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import kotlin.test.Test
import kotlin.test.assertTrue

/** The app of the variant `play` (TC-PO-21). */
@OptIn(ExperimentalTestApi::class)
class PlayServicesTest : MapperOnScreen() {
    private val gps = ScriptedReceivers(hasPorts = false, PositionLabel.GPS, "gps-fake")
    private val fused = ScriptedReceivers(hasPorts = false, PositionLabel.FUSED, "fused-fake")
    override val ofThePhone = listOf(gps, fused)

    private fun ComposeUiTest.awaitSource(id: String) =
        waitUntil(timeoutMillis = 10_000) { settings.observe(ReceiverSettings.source).value == id }

    /** They come to work only when the user has chosen them. */
    @Test
    fun theUserChoosesThem() {
        // As the start of the app does it
        runBlocking { settings.set(ReceiverSettings.source, "gps-fake") }
        onScreen(size = DpSize(1000.dp, 1500.dp)) {
            click("Settings")
            await("This phone’s GPS")
            click("Mapping")
            await("What Google receives for it follows from the location settings of your phone.")
            assertTrue(fused.sources.isEmpty())
            onNodeWithText("Google Play services").performClick()
            awaitSource("fused-fake")
            waitUntil(timeoutMillis = 10_000) { fused.sources[null]?.status?.value == SourceStatus.Running }
            val source = fused.sources.getValue(null)
            for ((problem, words) in mapOf(
                SourceProblem.NO_SERVICE to "Google Play services do not work on this phone",
                SourceProblem.SWITCHED_OFF to "location off",
                SourceProblem.NO_PERMISSION to "location not allowed",
            )) {
                source.status.value = SourceStatus.Unavailable(problem)
                await(words)
            }
            source.status.value = SourceStatus.Running
            source.fixes.tryEmit(Fix(clock.now(), 52.0, 5.0, PositionLabel.FUSED, accuracyM = 4.0))
            await("52.00000, 5.00000")
        }
    }

    @Test
    fun thePrivacyPageNamesGoogle() =
        onScreen(size = DpSize(1000.dp, 1500.dp)) {
            click("Settings")
            click("About")
            click("Privacy")
            await("Only when you have chosen them as the source of the position.")
        }
}
