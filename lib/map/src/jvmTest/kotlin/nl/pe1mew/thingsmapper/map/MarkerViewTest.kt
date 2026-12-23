// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import nl.pe1mew.thingsmapper.core.LevelClass
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-MA-12, TC-MA-13. */
class MarkerViewTest : MapImageTest() {
    /** Three gateways at one place with a point on them, two that stand alone, and one that is hidden behind a name. */
    private fun gateways(camera: Camera): List<Int> {
        fun at(
            px: Int,
            py: Int,
            id: String,
        ) = scene.addGateway(
            WebMercator.lat(camera.worldY(px.toDouble(), py.toDouble())),
            WebMercator.lon(camera.worldX(px.toDouble(), py.toDouble())),
            id,
        )
        val three = listOf("gw-harbour", "gw-church", "gw-school").map { at(100, 150, it) }
        val all = three + at(280, 80, "gw-tower") + at(300, 220, "eui-58a0cbfffe800b31") + at(330, 80, "gw-near")
        val lat = WebMercator.lat(camera.worldY(100.0, 150.0))
        val lon = WebMercator.lon(camera.worldX(100.0, 150.0))
        scene.addPoint(lat, lon, LevelClass.GREEN)
        scene.latest(mapOf(all[1] to LevelClass.ORANGE, all[2] to LevelClass.RED, all[4] to LevelClass.CYAN))
        return all
    }

    private fun Bitmap.has(
        colour: Color,
        area: IntRect,
    ) = (area.left..<area.right).any { x -> (area.top..<area.bottom).any { getColor(x, it) == colour.toArgb() } }

    /** TC-MA-12, TC-MA-13. */
    @Test
    fun gatewaysAtOnePlaceAreSpreadNearbyAndCountedFarAway() {
        val near = Camera.at(52.0, 5.0, 17.0, view)
        val gateways = gateways(near)
        for (style in listOf(MapStyle.STANDARD, MapStyle.NIGHT)) {
            val suffix = style.name.lowercase()
            val image = draw("gateways-near-$suffix", style, MapState(scene, near))
            assertEquals(LevelClass.GREEN.rgb, image.rgb(100, 150), "the point is on top")
            // The first one at the top, the others below, clockwise
            assertEquals(style.colours.surface.toArgb(), image.getColor(100, 137))
            assertEquals(LevelClass.ORANGE.rgb, image.rgb(112, 157))
            assertEquals(LevelClass.RED.rgb, image.rgb(88, 157))
            val text = style.colours.outline
            assertTrue(image.has(text, IntRect(122, 148, 200, 166)), "a name to the right")
            assertTrue(image.has(text, IntRect(0, 148, 78, 166)), "and one to the left")
            assertTrue(image.has(text, IntRect(170, 70, 270, 90)), "gw-tower has no room to the right")

            val far = MapState(scene, near.copy(zoom = 12.0)).apply { layers = MapLayers(points = false) }
            val small = draw("gateways-far-$suffix", style, far)
            assertEquals(
                gateways.size,
                checkNotNull(far.sharp)
                    .markers.all
                    .single()
                    .gateways.size,
            )
            assertEquals(LevelClass.RED.rgb, small.rgb(197, 150), "the best level of the group")
            assertEquals(style.colours.surface.toArgb(), small.getColor(205, 138), "the count beside it")
            assertTrue(small.has(text, IntRect(208, 132, 214, 142)), "a number")
        }
    }

    /** TC-MA-13, REQ-F-169. */
    @Test
    fun aTapOpensAGatewayAndZoomsInOnAGroup() {
        val near = Camera.at(52.0, 5.0, 17.0, view)
        val all = gateways(near)
        val state = MapState(scene, near)
        val opened = mutableListOf<Int>()
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize(), onGateway = opened::add)
            }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        frame()
        window.touch(Offset(300f, 240f))
        window.touch(Offset(200f, 150f))
        window.touch(Offset(112f, 157f))
        frame()
        assertEquals(listOf(all[4], all[1]), opened)

        state.camera = near.copy(zoom = 13.0)
        frame()
        val group = checkNotNull(state.markers().of(all[0]))
        val at = group.on(state.camera)
        window.touch(at)
        repeat(40) { frame() }
        assertEquals(2, opened.size)
        assertTrue(state.camera.zoom > 13)
        val still = state.markers().of(all[0])
        assertTrue(group.gateways.any { it !in checkNotNull(still).gateways }, "it falls apart")
        val x =
            group.gateways.sumOf {
                state.camera.screenX(
                    scene
                        .current()
                        .data.gateways.x[it],
                    0.0,
                )
            }
        assertEquals(200.0, x / group.gateways.size, 1.0, "in the middle")
        window.close()
    }

    /** A gateway that is new shows on the next frame, and among the others as soon as there is a new picture. */
    @Test
    fun aNewGatewayIsAddedToItsGroup() {
        val gateway = scene.addGateway(lat(150), lon(200), "one")
        val state = MapState(scene, camera)
        draw("group-later", state = state) {
            assertFalse(state.needsSharp())
            scene.addGateway(lat(150), lon(203), "two")
            scene.latest(mapOf(1 to LevelClass.RED))
            state.changed()
            assertTrue(state.needsSharp())
        }
        assertEquals(
            listOf(0, 1),
            state.sharp
                ?.markers
                ?.of(gateway)
                ?.gateways,
        )
    }
}
