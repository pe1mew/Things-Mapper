// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** SCR-03, on the whole application. */
@OptIn(ExperimentalTestApi::class)
class DriveScreenTest : MapperOnScreen() {
    private val upright = DpSize(360.dp, 640.dp)
    private val sideways = DpSize(740.dp, 360.dp)

    private fun ComposeUiTest.openDrive() = onNodeWithText("Drive").performClick()

    /** A figure is read out with its name and its unit. */
    private fun ComposeUiTest.awaitFigure(vararg words: String) =
        waitUntil(timeoutMillis = LONG) {
            val all = words.map { hasText(it) }.reduce { one, other -> one.and(other) }
            onAllNodes(all).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun aPacketFromTheServerInFigures() {
        prepare()
        for (size in listOf(upright, sideways)) {
            onScreen(size = size) {
                openDrive()
                awaitFigure("BEST RSSI", "—", "dBm")
                drive()
                onNodeWithText("Start").performClick()
                awaitNamed("Connection, Van, connected")
                awaitFigure("PACKETS", "0")
                receive()
                awaitFigure("BEST RSSI", "−112", "dBm")
                awaitFigure("BEST SNR", "7.5", "dB")
                awaitFigure("GATEWAYS", "1")
                awaitFigure("PACKETS", "1")
                awaitFigure("AGE", "1 s")
                awaitFigure("AGE", "2 s")
                assertTrue(isNamed("Position, 4 m · 11 sat"))
                assertTrue(isNamed("Mapping · "))
                assertTrue(isNamed("Upload, upload off"))
                onNodeWithText("Stop").performClick()
                await("Start")
            }
        }
    }

    /** Where it is night at the time of the tests, or day. */
    private fun mappedAt(lon: Double) =
        runBlocking {
            stores.sessions.start(exampleSession())
            val measurement = exampleMeasurement(position = examplePosition().copy(lat = 0.0, lon = lon))
            stores.measurements.storeUplink(StoredUplink(measurement, emptyList(), emptyList()))
        }

    private fun ComposeUiTest.isDark(): Boolean {
        val picture = onRoot().captureToImage().toPixelMap()
        // Beside the bars of the drive view, and in the navigation below it
        val ground = picture[3, picture.height / 2]
        val navigation = picture[picture.width - 3, picture.height - 3]
        val isDark = navigation == Colours.DARK.card
        assertEquals(if (isDark) Colours.DARK.card else Colours.LIGHT.card, navigation)
        if (has("BEST RSSI")) assertEquals(if (isDark) Colours.DARK.surface else Colours.LIGHT.surface, ground)
        return isDark
    }

    /** TC-SO-05: from sunset to sunrise whatever the theme, and only this screen. */
    @Test
    fun itIsDarkAtNight() {
        runBlocking { settings.set(DisplaySettings.theme, Theme.LIGHT) }
        mappedAt(lon = 150.0)
        onScreen(size = upright) {
            openDrive()
            waitUntil(timeoutMillis = LONG) { isDark() }
            onNodeWithText("Map").performClick()
            assertFalse(isDark())
        }
    }

    @Test
    fun byDayItFollowsTheTheme() {
        mappedAt(lon = 5.0)
        for (isDark in listOf(false, true)) {
            onScreen(size = upright, isDark = isDark) {
                openDrive()
                await("BEST RSSI")
                assertEquals(isDark, isDark())
            }
        }
    }

    private fun ComposeUiTest.place(name: String): Rect =
        onNode(hasContentDescription(name, substring = true).or(hasText(name, substring = true)))
            .fetchSemanticsNode()
            .boundsInRoot

    /** The state and *Start* can be seen at any time (04 GUI design, SCR-03). */
    @Test
    fun aBannerLiesOverTheLowerFiguresOnly() {
        prepare()
        for (size in listOf(upright, sideways, DpSize(568.dp, 320.dp))) {
            onScreen(size = size) {
                openDrive()
                onNodeWithText("Start").performClick()
                awaitNamed("Connection, Van, connected")
                network.links
                    .last()
                    .state.value = LinkState.Failed(LinkError.NotAuthorised)
                await("Mapping stopped: the server refused the key.")
                val banner = place("Mapping stopped: the").let { it.copy(bottom = place("Close").bottom) }
                for (free in listOf("Connection, ", "Position, ", "Upload, ", "Start", "BEST RSSI")) {
                    assertFalse(banner.overlaps(place(free)), "$size: $free at ${place(free)}, banner at $banner")
                }
                // Nothing that leads away from here; the map has it
                assertFalse(has("Edit profile"))
                onNodeWithContentDescription("Close").performClick()
                waitUntil(timeoutMillis = LONG) { !has("Mapping stopped") }
                onNodeWithText("Start").performClick()
                awaitNamed("Connection, Van, connected")
                onNodeWithText("Stop").performClick()
                await("0 packets")
                val summary = place("Close").let { it.copy(left = place("0 packets").left) }
                for (free in listOf("Connection, ", "Position, ", "Upload, ", "Start")) {
                    assertFalse(summary.overlaps(place(free)), "$size: $free at ${place(free)}, summary at $summary")
                }
                onNodeWithContentDescription("Close").performClick()
            }
        }
    }
}
