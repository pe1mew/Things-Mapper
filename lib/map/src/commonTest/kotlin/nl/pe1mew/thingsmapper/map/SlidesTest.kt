// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** TC-MA-15: a point goes from its projected place to the final one in 200 ms (FDS-8.6). */
class SlidesTest {
    private val clock = TestTimeSource()
    private val scene = MapScene().apply { slides.clock = clock }
    private val points get() = scene.current().data.points

    private fun provisional(lon: Double = 5.0) = scene.addPoint(52.0, lon, LevelClass.RED, provisional = true)

    @Test
    fun aSettledPointSlidesToItsPlace() {
        val point = provisional()
        scene.settle(point, 52.2, 5.2)
        assertEquals(WebMercator.x(5.0), points.x[point])
        clock += 50.milliseconds
        scene.slide()
        assertEquals(WebMercator.x(5.05), points.x[point], 1e-12)
        val quarter = WebMercator.y(52.0) + (WebMercator.y(52.2) - WebMercator.y(52.0)) / 4
        assertEquals(quarter, points.y[point], 1e-12)
        assertTrue(scene.snapshot().isProvisional(point), "a picture must not show it on its way")
        val before = scene.version
        clock += 150.milliseconds
        scene.slide()
        assertEquals(WebMercator.x(5.2) to WebMercator.y(52.2), points.x[point] to points.y[point])
        assertFalse(scene.snapshot().isProvisional(point))
        assertTrue(scene.version > before, "the pictures have to show it now")
        assertTrue(scene.slides.isEmpty)
    }

    @Test
    fun aSystemWithoutAnimationsMakesItJump() {
        val point = provisional()
        scene.settle(point, 52.2, 5.2)
        scene.slide(scale = 0f)
        assertEquals(WebMercator.x(5.2), points.x[point])
        assertTrue(scene.slides.isEmpty)
    }

    /** With the display off nothing draws, and hours of points must not wait for that. */
    @Test
    fun pointsArriveWithoutAMapOnTheScreen() {
        repeat(50) {
            scene.settle(provisional(), 52.2, 5.2)
            clock += 1.milliseconds * 1000
        }
        assertEquals(1, scene.provisional.size)
        assertEquals(WebMercator.x(5.2), points.x[48])
    }

    @Test
    fun itTakesTheShorterWayAroundTheWorld() {
        val point = provisional(lon = 179.9)
        scene.settle(point, 52.0, -179.9)
        clock += 100.milliseconds
        scene.slide()
        assertEquals(1.0, points.x[point], 1e-9)
        clock += 100.milliseconds
        scene.slide()
        assertEquals(WebMercator.x(-179.9), points.x[point])
    }

    /** In a session without the position of the app the map goes to where the point goes. */
    @Test
    fun theMapFollowsToTheFinalPlace() {
        val map = MapState(scene, Camera.at(52.0, 5.0, 16.0, Viewport(400, 300)))
        map.following.mode = FollowMode.NEWEST_POINT
        val point = provisional()
        map.changed()
        scene.settle(point, 52.001, 5.001)
        map.changed()
        assertEquals(WebMercator.x(5.001) to WebMercator.y(52.001), map.camera.x to map.camera.y)
    }
}
