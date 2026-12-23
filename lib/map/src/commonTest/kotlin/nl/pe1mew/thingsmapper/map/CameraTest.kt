// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CameraTest {
    private val view = Viewport(800, 480)

    private fun near(
        expected: Double,
        actual: Double,
        within: Double = 1e-9,
    ) = assertTrue(abs(expected - actual) < within, "expected $expected, was $actual")

    /** TC-MA-01. */
    @Test
    fun aPlaceSurvivesTheWayToTheScreenAndBack() {
        for (zoom in 2..19) {
            for (turn in listOf(0.0, 30.0, 200.0)) {
                val camera = Camera.at(52.0, 5.0, zoom.toDouble(), view).copy(rotationDeg = turn)
                val x = WebMercator.x(5.01)
                val y = WebMercator.y(51.99)
                val px = camera.screenX(x, y)
                val py = camera.screenY(x, y)
                near(x, camera.worldX(px, py))
                near(y, camera.worldY(px, py))
            }
        }
    }

    /** TC-MA-01. */
    @Test
    fun aPlaceSurvivesTheWayToTheMapAndBack() {
        listOf(-85.0 to -180.0, -33.9 to 151.2, 0.0 to 0.0, 52.0 to 5.0, 85.0 to 179.9).forEach { (lat, lon) ->
            near(lat, WebMercator.lat(WebMercator.y(lat)))
            near(lon, WebMercator.lon(WebMercator.x(lon)))
        }
        near(0.5, WebMercator.y(0.0))
        near(0.0, WebMercator.y(90.0))
        near(1.0, WebMercator.y(-90.0))
    }

    /** TC-MA-02: at zoom 13 the tile of 52° N, 5° E is 4209, 2705. */
    @Test
    fun findsTheTilesInView() {
        val tiles = Camera.at(52.0, 5.0, 13.0, view).visibleTiles()
        assertTrue(VisibleTile(TileId(13, 4209, 2705), 4209) in tiles)
        assertTrue(tiles.size in 8..15, "${tiles.size}")
        assertEquals(tiles.size, tiles.toSet().size)
    }

    /** TC-MA-02. */
    @Test
    fun theTilesCoverTheScreenAlsoWhenTurned() {
        for (turn in listOf(0.0, 45.0, 90.0, 217.0)) {
            val camera = Camera.at(52.0, 5.0, 13.4, view).copy(rotationDeg = turn)
            val tiles = camera.visibleTiles().map { it.id }.toSet()
            for (px in 0..800 step 50) {
                for (py in 0..480 step 40) {
                    val n = 1 shl 13
                    val x = (camera.worldX(px.toDouble(), py.toDouble()) * n).toInt()
                    val y = (camera.worldY(px.toDouble(), py.toDouble()) * n).toInt()
                    assertTrue(TileId(13, x, y) in tiles, "$turn: $px, $py")
                }
            }
        }
    }

    /** TC-MA-02. */
    @Test
    fun crossesTheDateLine() {
        val camera = Camera.at(0.0, 179.99, 10.0, view)
        val tiles = camera.visibleTiles()
        assertTrue(tiles.any { it.id.x == 1023 } && tiles.any { it.id.x == 0 && it.column == 1024 })
        // 0.02° further east, on the other side of the line
        val px = camera.screenX(WebMercator.x(-179.99), 0.5)
        near(400 + 0.02 / 360 * 256 * 1024, px, within = 1e-6)
    }

    /** TC-MA-02: the world ends in the north and south, and sources end at a zoom. */
    @Test
    fun asksForNoTileThatDoesNotExist() {
        assertTrue(Camera.at(85.0, 0.0, 2.0, view).visibleTiles().all { it.id.y in 0..3 && it.id.x in 0..3 })
        assertEquals(
            setOf(17),
            Camera
                .at(52.0, 5.0, 19.0, view)
                .visibleTiles(maxZoom = 17)
                .map { it.id.z }
                .toSet(),
        )
        val dense = Camera.at(52.0, 5.0, 13.0, view.copy(density = 2f))
        assertEquals(setOf(14), dense.visibleTiles().map { it.id.z }.toSet())
    }

    @Test
    fun zoomsAroundThePlaceUnderThePointer() {
        val camera = Camera.at(52.0, 5.0, 13.0, view)
        val next = camera.zoomed(15.0, 100.0, 50.0)
        near(camera.worldX(100.0, 50.0), next.worldX(100.0, 50.0))
        near(camera.worldY(100.0, 50.0), next.worldY(100.0, 50.0))
        assertEquals(Camera.MAX_ZOOM, camera.zoomed(30.0).zoom)
    }

    @Test
    fun followsTheFingerWhenDragged() {
        val camera = Camera.at(52.0, 5.0, 13.0, view).copy(rotationDeg = 90.0)
        val x = WebMercator.x(5.0)
        val y = WebMercator.y(52.0)
        val next = camera.panned(30.0, -20.0)
        near(430.0, next.screenX(x, y), within = 1e-6)
        near(220.0, next.screenY(x, y), within = 1e-6)
    }
}
