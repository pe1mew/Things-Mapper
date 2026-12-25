// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.testing.exampleReception
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The map with what lies on it and beside it, in the whole application. */
@OptIn(ExperimentalTestApi::class)
class MapScreenTest : MapperOnScreen() {
    private val phone = DpSize(360.dp, 640.dp)
    private val desktop = DpSize(1024.dp, 600.dp)
    private var count = 0L

    private fun ComposeUiTest.drive(lat: Double = 52.0) {
        awaitReceiver(SourceStatus.Running)
        val receiver = receivers.sources.getValue(ReceiverPort("/dev/one"))
        val fix = Fix(clock.now(), lat, 5.0, PositionLabel.NMEA, accuracyM = 4.0, satellites = 11)
        waitUntil(timeoutMillis = LONG) { receiver.fixes.subscriptionCount.value > 0 }
        receiver.fixes.tryEmit(fix)
        awaitNamed("4 m")
    }

    /** Received with a green level, 100 m from the car. */
    private fun heard(gateway: String = "gw-1") =
        exampleReception(gateway).copy(rssi = Dbm(-112.0), snr = Db(7.5), location = GatewayLocation(52.001, 5.001))

    private fun ComposeUiTest.receive(
        reception: Reception = heard(),
        number: Long = ++count,
    ) {
        waitUntil(timeoutMillis = LONG) { network.links.isNotEmpty() }
        val uplink =
            ParsedUplink(
                DeviceIds("app", "node-1", null),
                clock.now(),
                clock.now(),
                RadioParams(),
                listOf(reception),
                NodePosition.Missing(NoPositionReason.NOT_DECODED),
                fCnt = number,
            )
        val message = network.adapter.message("node-1", ParseResult.Parsed(uplink), clock.now())
        network.links.last().deliver(message)
    }

    /** Pixels of the colour of the points, without those of the legend. */
    private fun ComposeUiTest.greens() = pixels(Color.Green)

    private fun ComposeUiTest.pixels(colour: Color): Int {
        val picture = onRoot().captureToImage().toPixelMap()
        return (0..<picture.width).sumOf { x -> (0..<picture.height).count { picture[x, it] == colour } }
    }

    private fun set(block: suspend MapSettings.() -> Unit) = runBlocking { MapSettings.block() }

    private fun storedView() = settings.observe(MapSettings.view).value

    /** From the server to the map, with its figures beside it. */
    @Test
    fun aPacketIsOnTheMapAndInThePanel() {
        prepare()
        set { settings.set(legend, false) }
        onScreen(size = desktop) {
            await("Start mapping")
            drive()
            assertEquals(0, greens())
            assertTrue(has("— no packet"))
            onNodeWithText("Start mapping").performClick()
            await("Stop mapping")
            receive()
            await("gw-1")
            for (text in listOf(
                "−112 dBm",
                "7.5 dB",
                "node-1 · FCnt 1",
                "GNSS receiver",
                "52.00000, 5.00000",
            )) {
                await(text)
            }
            waitUntil(timeoutMillis = LONG) { greens() > 50 }
            onNodeWithText("Stop mapping").performClick()
            await("Start mapping")
            assertTrue(greens() > 50, "the points stay until the next session")
            onNodeWithText("Start mapping").performClick()
            await("Stop mapping")
            waitUntil(timeoutMillis = LONG) { greens() == 0 }
        }
    }

    /** The network server sends an uplink again when a slower gateway reports it too. */
    @Test
    fun aCopyOfThePacketChangesItsPoint() {
        prepare()
        runBlocking { settings.set(MappingSettings.mergeDuplicates, true) }
        set { settings.set(legend, false) }
        onScreen(size = phone) {
            drive()
            press("Start")
            awaitNamed("Stop")
            receive()
            waitUntil(timeoutMillis = LONG) { greens() > 50 }
            assertEquals(0, pixels(Color.Red))
            receive(heard("gw-2").copy(rssi = Dbm(-90.0), location = GatewayLocation(51.999, 5.001)), count)
            waitUntil(timeoutMillis = LONG) { pixels(Color.Red) > 50 }
        }
    }

    /** TC-MA-06. */
    @Test
    fun theLayersWorkAtOnceAndSurviveARestart() {
        prepare()
        set { settings.set(legend, false) }
        onScreen(size = phone) {
            drive()
            press("Start")
            awaitNamed("Stop")
            receive()
            waitUntil(timeoutMillis = LONG) { greens() > 50 }
            press("Map layers")
            onNodeWithText("Standard").assertIsSelected()
            onNodeWithText("Night").performClick()
            onNodeWithText("Night").assertIsSelected()
            onNodeWithText("Points").assertIsOn().performClick()
            onNodeWithText("Points").assertIsOff()
            onNodeWithText("Gateways").performClick()
            waitUntil(timeoutMillis = LONG) { greens() == 0 }
            assertTrue(has("Your points are hidden"))
            onNodeWithText("Legend").assertIsOff().performClick()
            press("Close")
            waitUntil(timeoutMillis = LONG) { !has("Standard") }
            await("> −100 dBm")
            onNodeWithText("Drive").performClick()
            assertFalse(has("Your points are hidden"), "that matters on the map only")
        }
        // The next start of the application
        onScreen(size = phone) {
            onNodeWithText("Show").performClick()
            waitUntil(timeoutMillis = LONG) { !has("Your points are hidden") }
        }
        with(MapSettings) {
            assertEquals(BaseMap.NIGHT, settings.observe(baseMap).value)
            assertEquals(
                listOf(true, true, false, true),
                listOf(points, lines, gateways, legend).map {
                    settings.observe(it).value
                },
            )
        }
    }

    @Test
    fun theSheetClosesWithASwipeAndWithBack() =
        onScreen(size = phone) {
            press("Map layers")
            await("Standard")
            onNodeWithText("Map layers").performTouchInput { swipe(center, center + Offset(0f, 30f)) }
            waitForIdle()
            assertTrue(has("Standard"), "too short")
            onNodeWithText("Map layers").performTouchInput { swipe(center, center + Offset(0f, 200f)) }
            waitUntil(timeoutMillis = LONG) { !has("Standard") }
            press("Map layers")
            await("Standard")
            runOnIdle { back.backCompleted() }
            waitUntil(timeoutMillis = LONG) { !has("Standard") }
        }

    /** The standard map has the colours of the theme (REQ-F-061). */
    @Test
    fun theMapIsDarkInTheDark() {
        for (isDark in listOf(false, true)) {
            onScreen(size = phone, isDark = isDark) {
                waitUntil(timeoutMillis = LONG) {
                    val ground = onRoot().captureToImage().toPixelMap()[180, 200]
                    ground.luminance() < 0.2f == isDark
                }
            }
        }
    }

    @Test
    fun theLegendFolds() =
        onScreen(size = phone) {
            onNodeWithText("> −105").performClick()
            waitUntil(timeoutMillis = LONG) { !has("> −105") }
        }

    /** REQ-F-067. */
    @Test
    fun theMapOpensWhereItWas() {
        set { settings.set(view, "52.0,5.0,14.0") }
        onScreen(size = desktop) {
            waitUntil(timeoutMillis = LONG) { asked.any { "/14/" in it } }
            onRoot().performTouchInput { swipe(Offset(300f, 300f), Offset(400f, 300f)) }
            waitUntil(timeoutMillis = LONG) { storedView() != "52.0,5.0,14.0" }
            val (lat, lon, zoom) = storedView().split(',').map { it.toDouble() }
            assertEquals(52.0 to 14.0, lat to zoom)
            assertTrue(lon in 4.98..4.999, "$lon")
        }
    }

    @Test
    fun aMapThatWasNeverMovedIsNotKept() =
        onScreen(size = desktop) {
            waitUntil(timeoutMillis = LONG) { asked.any { "/2/" in it } }
            // Kept, a view that was only zoomed would be where the next start begins, and not at street level
            onRoot().performKeyInput { pressKey(Key.Equals) }
            waitUntil(timeoutMillis = LONG) { asked.any { "/3/" in it } }
            Thread.sleep(2500)
            waitForIdle()
            assertEquals("", storedView())
        }

    /** FDS-8.4: where the nodes send their own position, that of the mapper has no place on the map. */
    @Test
    fun theOwnPositionShowsOnlyWhereItIsUsed() {
        prepare()
        onScreen(size = phone) {
            drive()
            val model = MapModel(app, supply)
            waitUntil(timeoutMillis = LONG) {
                model.state.value.map.position != null
            }
            runBlocking { stores.profiles.save(van.withOwnPosition("node-1")) }
            waitUntil(timeoutMillis = LONG) {
                model.state.value.map.position == null
            }
        }
    }

    /** The keys of SCR-20. */
    @Test
    fun theKeysOfTheDesktop() {
        prepare()
        onScreen(size = desktop) {
            await("Van")
            awaitNamed("Van, ready")
            onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Spacebar) } }
            waitForIdle()
            assertTrue(network.links.isEmpty())
            onRoot().performKeyInput { pressKey(Key.Spacebar) }
            await("Stop mapping")
            onRoot().performKeyInput { pressKey(Key.L) }
            await("Standard")
            onRoot().performKeyInput { pressKey(Key.L) }
            waitUntil(timeoutMillis = LONG) { !has("Standard") }
            onRoot().performKeyInput { pressKey(Key.Spacebar) }
            await("Stop mapping?")
            onNodeWithText("Cancel").performClick()
            waitUntil(timeoutMillis = LONG) { !has("Stop mapping?") }
            assertTrue(has("Stop mapping"))
            onRoot().performKeyInput { pressKey(Key.Spacebar) }
            await("Stop mapping?")
            onNodeWithText("Stop").performClick()
            await("Start mapping")
        }
    }

    @Test
    fun theKeysMoveTheMap() {
        prepare()
        set { settings.set(view, "52.0,5.0,14.0") }
        onScreen(size = desktop) {
            drive()
            onRoot().performTouchInput { swipe(Offset(300f, 300f), Offset(400f, 300f)) }
            awaitNamed("Back to my position")
            onRoot().performKeyInput { pressKey(Key.F) }
            waitUntil(timeoutMillis = LONG) { !isNamed("Back to my position") }
            onRoot().performKeyInput { pressKey(Key.Equals) }
            waitUntil(timeoutMillis = LONG) { asked.any { "/15/" in it } }
            repeat(2) { onRoot().performKeyInput { pressKey(Key.Minus) } }
            waitUntil(timeoutMillis = LONG) { asked.any { "/13/" in it } }
        }
    }

    /** TC-KI-09 for the map: SCR-30. */
    @Test
    fun theKioskShowsFiguresAndLayersBesideTheMap() {
        prepare()
        onScreen(isKiosk = true) {
            drive()
            onNodeWithText("Start").performClick()
            await("Stop")
            assertTrue(has("—"))
            receive()
            for (text in listOf("−112", "7.5", "1 packet · ")) await(text)
            press("Map layers")
            await("Standard")
            assertFalse(has("BEST RSSI"))
            onNodeWithText("Stop").assertExists()
            press("Map layers")
            await("BEST RSSI")
            press("Settings")
            await("Back to the map")
        }
    }

    /** TC-MA-20, for the size of the display. */
    @Test
    fun nothingOnTheMapOverlaps() {
        prepare()
        val sizes = listOf(DpSize(320.dp, 568.dp), phone, DpSize(740.dp, 360.dp), desktop)
        for (size in sizes) {
            onScreen(size = size) {
                drive()
                onRoot().performTouchInput { swipe(Offset(150f, 200f), Offset(190f, 200f)) }
                awaitNamed("Back to my position")
                val screen = Rect(0f, 0f, size.width.value, size.height.value)
                val controls =
                    // The name of the source can be tapped a little above its strip, where the controls go first
                    onAllNodes(hasClickAction() and !hasContentDescription("©", substring = true))
                        .fetchSemanticsNodes()
                        .map { "${it.config}" to it.boundsInRoot }
                assertTrue(controls.size >= 8, "${controls.size}")
                for ((i, one) in controls.withIndex()) {
                    assertEquals(one.second, one.second.intersect(screen), "$size ${one.first}")
                    for (other in controls.drop(i + 1)) {
                        assertFalse(one.second.overlaps(other.second), "$size ${one.first} and ${other.first}")
                    }
                }
            }
        }
    }

    /** What the map follows stays in view above the sheet. */
    @Test
    fun theMapMakesRoomForTheSheet() {
        prepare()
        set {
            settings.set(view, "52.0,5.0,14.0")
            settings.set(legend, false)
        }
        onScreen(size = phone) {
            press("Start")
            awaitNamed("Stop")
            drive()
            receive()
            waitUntil(timeoutMillis = LONG) { greens() > 50 }
            val before = greenRow()
            press("Map layers")
            waitUntil(timeoutMillis = LONG) { greens() > 50 && greenRow() < before - 50 }
            press("Close")
            waitUntil(timeoutMillis = LONG) { greens() > 50 && greenRow() == before }
            assertNotEquals(0, before)
        }
    }

    /** The lowest row with a point. */
    private fun ComposeUiTest.greenRow(): Int {
        val picture = onRoot().captureToImage().toPixelMap()
        return (picture.height - 1 downTo 0).firstOrNull { y ->
            (0..<picture.width).any { picture[it, y] == Color.Green }
        } ?: 0
    }
}
