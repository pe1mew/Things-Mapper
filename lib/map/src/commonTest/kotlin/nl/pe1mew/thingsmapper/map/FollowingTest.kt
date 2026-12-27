// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** FDS-8.4. */
class FollowingTest {
    private val camera = Camera.at(52.0, 5.0, 13.0, Viewport(400, 300))
    private val scene = MapScene()
    private val state = MapState(scene, camera)

    private fun fix(
        lat: Double,
        lon: Double,
        bearing: Double? = null,
        speed: Double? = 14.0,
    ) = Fix(EpochNanos(0), lat, lon, PositionLabel.GPS, bearing = bearing, speed = speed)

    private fun about(accuracyM: Double) = Fix(EpochNanos(0), 52.0, 5.0, PositionLabel.NETWORK, accuracyM = accuracyM)

    /** TC-PO-22: all of the circle can be seen, and an exact position brings the zoom of before back. */
    @Test
    fun anApproximatePositionGetsTheRoomItNeeds() {
        state.position = about(5000.0)
        assertTrue(state.isAt(52.0, 5.0) && state.isApproximate)
        assertTrue(state.camera.zoom < 13.0)
        assertTrue(abs(state.position!!.radius(state.camera) - 0.4 * 300) < 0.01)
        state.position = about(50.0)
        assertEquals(13.0, state.camera.zoom, "never closer than the map was")
        state.position = about(5000.0)
        state.position = fix(52.01, 5.01)
        assertEquals(13.0, state.camera.zoom)
        assertFalse(state.isApproximate)
    }

    /** The position may be there before the map has its size, and a phone turns. */
    @Test
    fun theCircleFitsAgainInAnotherSize() {
        val new = MapState(scene, camera.copy(viewport = Viewport(1, 1)))
        new.position = about(5000.0)
        for (height in listOf(300, 200)) {
            new.resize(Viewport(400, height))
            assertTrue(abs(new.position!!.radius(new.camera) - 0.4 * height) < 0.01)
        }
        new.position = fix(52.01, 5.01)
        assertEquals(13.0, new.camera.zoom)
    }

    @Test
    fun theZoomOfTheUserStaysDuringAnApproximatePosition() {
        state.position = about(5000.0)
        state.zoomTo(14.5, Offset.Zero)
        state.position = about(4000.0)
        assertEquals(14.5, state.camera.zoom)
        state.position = fix(52.01, 5.01)
        assertEquals(14.5, state.camera.zoom)
    }

    /** At the very first start, indoors. */
    @Test
    fun aNewMapGoesToStreetLevelOnlyForAnExactPosition() {
        val new = MapState(scene, camera.copy(zoom = 2.0), isNew = true)
        new.position = about(2000.0)
        assertTrue(new.isNew && new.camera.zoom in 10.0..14.0)
        val next = new.next(MapScene())
        next.position = fix(52.01, 5.01)
        assertEquals(16.0, next.camera.zoom)
        assertFalse(next.isNew)
    }

    /** The direction that is up on the map after the next position. */
    private fun upAfter(
        bearing: Double?,
        speed: Double? = 14.0,
    ): Double {
        state.position = fix(52.0, 5.0, bearing, speed)
        return (0.0 - state.camera.rotationDeg).mod(360.0)
    }

    private fun MapState.isAt(
        lat: Double,
        lon: Double,
    ) = camera.x == WebMercator.x(lon) && camera.y == WebMercator.y(lat)

    private fun newPoint(
        lat: Double,
        lon: Double,
        look: PointLook = PointLook.LIVE,
    ) {
        scene.addPoint(lat, lon, LevelClass.GREEN, look)
        state.changed()
    }

    /** TC-MA-07. */
    @Test
    fun theMapFollowsUntilItIsDraggedAway() {
        state.position = fix(52.01, 5.01)
        assertTrue(state.isAt(52.01, 5.01))
        assertEquals(13.0, state.camera.zoom)
        state.dragged(Offset(30f, 0f))
        assertFalse(state.following.isOn)
        val away = state.camera
        state.position = fix(52.02, 5.02)
        assertEquals(away, state.camera)
        state.following.resume()
        assertTrue(state.following.isOn && state.isAt(52.02, 5.02))
        state.position = fix(52.03, 5.03)
        assertTrue(state.isAt(52.03, 5.03))
    }

    @Test
    fun zoomingKeepsWhatIsFollowedInTheCentre() {
        state.position = fix(52.01, 5.01)
        state.zoomBy(1.0, Offset(10f, 10f))
        state.pinched(Offset(40f, 40f), 1f, Offset(10f, 10f))
        assertTrue(state.following.isOn && state.isAt(52.01, 5.01))
        assertEquals(15.0, state.camera.zoom)
        // Without anything to follow, around the place itself
        state.position = null
        state.zoomBy(1.0, Offset(10f, 10f))
        assertFalse(state.isAt(52.01, 5.01))
        assertTrue(state.following.isOn)
    }

    /** TC-MA-14. */
    @Test
    fun theFirstPositionBringsANewMapToStreetLevel() {
        val new = MapState(scene, camera, isNew = true)
        new.position = fix(52.01, 5.01)
        assertEquals(16.0, new.camera.zoom)
        assertTrue(new.isAt(52.01, 5.01))
        new.zoomBy(-2.0, Offset.Zero)
        new.position = fix(52.02, 5.01)
        assertEquals(14.0, new.camera.zoom)

        val nodes = MapState(scene, camera, isNew = true)
        nodes.following.mode = FollowMode.NEWEST_POINT_OUTSIDE
        scene.addPoint(52.001, 5.001, LevelClass.GREEN)
        nodes.changed()
        assertEquals(16.0, nodes.camera.zoom)
        assertTrue(nodes.isAt(52.001, 5.001))

        val moved = MapState(scene, camera, isNew = true)
        moved.dragged(Offset(30f, 0f))
        moved.following.resume()
        moved.position = fix(52.01, 5.01)
        assertEquals(13.0, moved.camera.zoom)
    }

    /** TC-MA-17: one node with a position of its own. */
    @Test
    fun theMapFollowsTheNewestLivePoint() {
        newPoint(52.01, 5.01)
        assertEquals(camera, state.camera, "points move no map that follows the position")
        state.following.mode = FollowMode.NEWEST_POINT
        assertTrue(state.isAt(52.01, 5.01))
        newPoint(52.02, 5.02)
        assertTrue(state.isAt(52.02, 5.02))
        newPoint(52.03, 5.03, PointLook.LATE)
        assertTrue(state.isAt(52.02, 5.02), "a late point")
        state.dragged(Offset(30f, 0f))
        newPoint(52.04, 5.04)
        assertFalse(state.isAt(52.04, 5.04))
    }

    /** TC-MA-17: two nodes far apart. */
    @Test
    fun withSeveralNodesTheMapMovesOnlyForAPointOutside() {
        state.following.mode = FollowMode.NEWEST_POINT_OUTSIDE
        newPoint(52.001, 5.001)
        assertEquals(camera, state.camera)
        newPoint(52.3, 5.0)
        assertTrue(state.isAt(52.3, 5.0))
        newPoint(52.301, 5.001)
        assertTrue(state.isAt(52.3, 5.0))
        // At the very edge half of it would be hidden
        val edge = state.camera.run { WebMercator.lat(worldY(0.0, 290.0)) to WebMercator.lon(worldX(200.0, 0.0)) }
        newPoint(edge.first, edge.second)
        assertTrue(state.isAt(edge.first, edge.second))
        newPoint(edge.first, edge.second + 0.001)
        state.following.resume()
        assertTrue(state.isAt(edge.first, edge.second + 0.001), "the control brings it to the centre")
    }

    /** Beside a sheet the map follows in the part that is left (04 GUI design, SCR-02). */
    @Test
    fun theMapFollowsInThePartThatIsNotCovered() {
        state.position = fix(52.01, 5.01)

        fun place() =
            state.camera.run {
                val x = WebMercator.x(5.01)
                val y = WebMercator.y(52.01)
                screenX(x, y).roundToInt() to screenY(x, y).roundToInt()
            }
        assertEquals(200 to 150, place())
        state.margins = Margins(top = 40, bottom = 100)
        assertEquals(200 to 120, place())
        state.zoomBy(1.0, Offset(10f, 10f))
        assertEquals(200 to 120, place(), "zooming")
        state.margins = Margins(right = 120)
        assertEquals(140 to 150, place())
        state.dragged(Offset(30f, 0f))
        val away = state.camera
        state.margins = Margins()
        assertEquals(away, state.camera, "a map that was dragged away stays")
    }

    @Test
    fun aPointUnderASheetIsOutside() {
        state.following.mode = FollowMode.NEWEST_POINT_OUTSIDE
        val low = state.camera.run { WebMercator.lat(worldY(0.0, 230.0)) to WebMercator.lon(worldX(200.0, 0.0)) }
        newPoint(low.first, low.second)
        assertEquals(camera, state.camera)
        state.margins = Margins(bottom = 120)
        newPoint(low.first, low.second)
        assertNotEquals(camera, state.camera)
    }

    /** The next session has its own points, on the map as the user left it. */
    @Test
    fun theMapOfTheNextSessionShowsTheSamePlace() {
        state.position = fix(52.01, 5.01)
        state.dragged(Offset(30f, 0f))
        state.layers = MapLayers(lines = false)
        val next = state.next(MapScene())
        assertEquals(state.camera, next.camera)
        assertEquals(MapLayers(lines = false), next.layers)
        assertFalse(next.following.isOn || next.isNew)
        next.following.resume()
        assertTrue(next.isAt(52.01, 5.01))
        assertTrue(MapState(scene, camera, isNew = true).next(MapScene()).isNew)
        val nodes = MapState(scene, camera).apply { following.mode = FollowMode.NEWEST_POINT }.next(MapScene())
        assertEquals(FollowMode.NEWEST_POINT, nodes.following.mode)
    }

    /** A picture that takes longer than a second would never be finished if every step began a new one. */
    @Test
    fun theMapRestsWhileItFollows() {
        val rest = state.following.rest
        state.position = fix(52.0001, 5.0)
        state.position = fix(52.0002, 5.0)
        assertEquals(rest, state.following.rest)
        state.zoomBy(1.0, Offset.Zero)
        assertNotEquals(rest, state.following.rest)
        val zoomed = state.following.rest
        state.position = fix(52.0003, 5.0)
        assertEquals(zoomed, state.following.rest)
    }

    /** TC-MA-19, like the tests below. */
    @Test
    fun northIsUpUntilTheMapMayTurn() {
        assertEquals(0.0, upAfter(90.0))
        state.following.turns = true
        assertEquals(270.0, state.camera.rotationDeg.mod(360.0), "at once")
        val ahead = state.camera.run { screenX(WebMercator.x(5.001), y) to screenY(WebMercator.x(5.001), y) }
        assertEquals(200.0, ahead.first, 1e-6)
        assertTrue(ahead.second < 150, "what lies ahead, in the east, is above the middle")
        state.following.turns = false
        assertEquals(camera, state.camera)
    }

    @Test
    fun theMapTurnsInABendAndNotForLittle() {
        state.following.turns = true
        assertEquals(90.0, upAfter(90.0))
        assertEquals(90.0, upAfter(97.0))
        assertEquals(90.0, upAfter(81.0))
        assertEquals(105.0, upAfter(105.0))
        assertEquals(355.0, upAfter(355.0))
        assertEquals(355.0, upAfter(3.0), "8 degrees, past the north")
        assertEquals(7.0, upAfter(7.0))
    }

    @Test
    fun whoStandsStillKeepsTheDirection() {
        state.following.turns = true
        upAfter(90.0)
        assertEquals(90.0, upAfter(200.0, speed = 0.9))
        assertEquals(90.0, upAfter(null))
        assertEquals(200.0, upAfter(200.0, speed = 1.0))
        assertEquals(20.0, upAfter(20.0, speed = null), "a source that tells the direction only")
    }

    @Test
    fun aMapThatWasDraggedAwayKeepsItsDirection() {
        state.following.turns = true
        upAfter(90.0)
        state.dragged(Offset(30f, 0f))
        assertEquals(90.0, upAfter(180.0))
        state.following.resume()
        assertEquals(180.0, upAfter(180.0))
        state.dragged(Offset(30f, 0f))
        val away = state.camera
        state.following.turns = false
        assertEquals(away.copy(rotationDeg = 0.0), state.camera, "north is up at once, at the same place")
    }

    /** Also for a direction that is too little to turn the map for. */
    @Test
    fun theControlTurnsTheMapExactly() {
        state.following.turns = true
        upAfter(90.0)
        state.dragged(Offset(30f, 0f))
        upAfter(95.0)
        state.following.resume()
        assertEquals(95.0, upAfter(95.0))
    }

    @Test
    fun northIsUpWhenTheMapFollowsTheNewestPoint() {
        state.following.turns = true
        upAfter(90.0)
        state.following.mode = FollowMode.NEWEST_POINT
        assertEquals(0.0, state.camera.rotationDeg)
        newPoint(52.01, 5.01)
        assertEquals(0.0, upAfter(90.0))
        assertTrue(state.isAt(52.01, 5.01))
    }

    @Test
    fun theSettingDoesNotMoveAMapThatFollowsTheNewestPoint() {
        state.following.mode = FollowMode.NEWEST_POINT_OUTSIDE
        newPoint(52.0001, 5.0001)
        val before = state.camera
        state.following.turns = true
        assertEquals(before, state.camera)
    }
}
