// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.math.pow
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-MA-12, REQ-F-168. */
class MarkersTest {
    private val scene = MapScene()

    private fun markers(zoom: Double) = Markers(scene.current().data.gateways, zoom)

    /** A gateway so many dp from the middle of the map at zoom 15. */
    private fun gateway(
        dx: Double,
        dy: Double = 0.0,
        x: Double = 0.5,
    ): Int {
        val dp = 1 / (TILE_SIZE * 2.0.pow(15))
        return scene.addGateway(WebMercator.lat(0.4 + dy * dp), WebMercator.lon((x + dx * dp).mod(1.0)))
    }

    @Test
    fun threeAtOnePlaceAreOneSymbolFarAwayAndThreeNearby() {
        repeat(3) { gateway(0.0) }
        assertEquals(listOf(listOf(0, 1, 2)), markers(12.0).all.map { it.gateways })
        val near = markers(17.0).all
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), near.map { it.gateways })
        for (a in near) {
            assertTrue(a.isSpread)
            assertTrue(near.all { it === a || (it.beside - a.beside).getDistance() > 16 })
        }
        assertTrue(near.first().beside.y < -10, "the first one at the top")
        assertTrue(near[1].beside.x > 5, "then clockwise")
    }

    @Test
    fun oneThatTouchesNoOtherStandsWhereItIs() {
        gateway(0.0)
        gateway(17.0)
        assertTrue(markers(15.0).all.none { it.isGroup || it.isSpread })
        assertEquals(1, markers(14.0).all.size)
    }

    @Test
    fun theyAreNotSpreadOverANeighbour() {
        gateway(0.0)
        gateway(1.0)
        gateway(25.0)
        assertEquals(listOf(listOf(0, 1, 2)), markers(15.0).all.map { it.gateways }, "the count would lie on it")
        assertEquals(3, markers(17.0).all.size)
    }

    @Test
    fun onTheLargestMapNoneIsHiddenInAGroup() {
        repeat(40) { gateway(0.0) }
        repeat(3) { gateway(1.5) }
        val all = markers(Camera.MAX_ZOOM).all
        assertEquals(43, all.size)
        assertTrue(all.none { it.isGroup })
    }

    @Test
    fun theDateLineDoesNotSeparateNeighbours() {
        gateway(3.0, x = 0.0)
        gateway(-3.0, x = 0.0)
        assertEquals(1, markers(12.0).all.size)
        val spread = markers(16.0).all
        assertEquals(2, spread.size)
        assertTrue(spread.all { it.x.mod(1.0) < 1e-6 || it.x.mod(1.0) > 1 - 1e-6 })
    }

    /** For any gateways and zoom: each has one symbol, and no two symbols touch. */
    @Test
    fun noSymbolCoversAnother() {
        val random = Random(1)
        repeat(300) { gateway(random.nextDouble(-900.0, 900.0), random.nextDouble(-900.0, 900.0)) }
        val view = Viewport(1, 1)
        for (step in 0..<Camera.MAX_ZOOM.toInt() * 2) {
            val zoom = step / 2.0
            val markers = markers(zoom)
            assertEquals((0..<300).toList(), markers.all.flatMap { it.gateways }.sorted())
            (0..<300).forEach { assertTrue(it in checkNotNull(markers.of(it)).gateways) }
            val camera = Camera(0.5, 0.4, zoom, view)
            val all = markers.all
            val pairs = all.indices.flatMap { i -> (0..<i).map { all[i] to all[it] } }
            for ((a, b) in pairs) {
                val distance = (a.on(camera) - b.on(camera)).getDistance()
                assertTrue(distance > if (a.isGroup || b.isGroup) 25.9f else 14f, "$distance dp at zoom $zoom")
            }
        }
    }

    @Test
    fun aNewGatewayChangesOnlyWhatLiesAroundIt() {
        val random = Random(2)
        repeat(100) { gateway(random.nextDouble(-900.0, 900.0), random.nextDouble(-900.0, 900.0)) }
        val before = markers(14.0)
        val added = gateway(400.0, 0.0)
        val after = markers(14.0)
        assertNull(before.of(added))
        val changed =
            (0..<100).count {
                before.of(it)?.gateways?.toSet() !=
                    after
                        .of(it)
                        ?.gateways
                        ?.minus(added)
                        ?.toSet()
            }
        assertTrue(changed < 12, "$changed")
    }

    @Test
    fun aGroupHasTheBestLevelOfTheLatestUplink() {
        repeat(3) { gateway(0.0) }
        val group = markers(10.0).all.single()
        assertEquals(EARLIER, group.level(scene.current().data.gateways))
        scene.latest(mapOf(2 to LevelClass.CYAN, 0 to LevelClass.ORANGE))
        assertEquals(LevelClass.ORANGE.ordinal.toByte(), group.level(scene.current().data.gateways))
    }

    @Test
    fun aTapOnAGroupLeadsToAMapWhereItFallsApart() {
        gateway(0.0)
        gateway(4.0)
        gateway(900.0)
        val state = MapState(scene, Camera(0.5, 0.4, 11.0, Viewport(400, 300)))
        val group = checkNotNull(state.markerAt(Offset(210f, 160f)))
        assertEquals(listOf(0, 1), group.gateways)
        val camera = state.cameraFor(group)
        assertTrue(camera.zoom > 11 && Markers(scene.current().data.gateways, camera.zoom).of(0)?.isGroup == false)
        assertNull(state.markerAt(Offset(300f, 160f)))
        state.layers = MapLayers(gateways = false)
        assertNull(state.markerAt(Offset(210f, 160f)))
    }
}
