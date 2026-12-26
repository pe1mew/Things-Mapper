// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.EpochNanos
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** TC-MA-21, FDS-8.7: the line has few corners and still passes all places. */
class TrackTest {
    private val scene = MapScene()
    private val track get() = scene.current().data.track
    private var second = 0

    /** Metres per unit of the map at 52 degrees north. */
    private val metres = 40_075_016.7 * cos(52 * PI / 180)
    private val x0 = WebMercator.x(5.0)
    private val y0 = WebMercator.y(52.0)

    /** So many metres to the east and south of the start, a [step] later. */
    private fun travel(
        east: Double,
        south: Double = 0.0,
        step: Int = 1,
    ) {
        second += step
        val time = EpochNanos(second * 1_000_000_000L)
        scene.travel(WebMercator.lat(y0 + south / metres), WebMercator.lon(x0 + east / metres), time, 15.seconds)
    }

    private fun corners() = (0..<track.count).map { (track.x[it] - x0) * metres to (track.y[it] - y0) * metres }

    private fun distance(
        east: Double,
        south: Double,
    ) = corners().zipWithNext().minOf { (a, b) ->
        val (dx, dy) = b.first - a.first to b.second - a.second
        val along = (((east - a.first) * dx + (south - a.second) * dy) / (dx * dx + dy * dy)).coerceIn(0.0, 1.0)
        hypot(east - a.first - along * dx, south - a.second - along * dy)
    }

    @Test
    fun aStraightRoadIsOneLine() {
        repeat(1000) { travel(it * 25.0, south = if (it % 2 == 0) 0.4 else -0.4) }
        assertEquals(2, track.count)
        assertEquals(999 * 25.0, corners().last().first, 0.1, "up to the last place")
    }

    @Test
    fun aCornerStaysWhereItWas() {
        repeat(11) { travel(it * 10.0) }
        repeat(10) { travel(100.0, (it + 1) * 10.0) }
        assertEquals(3, track.count)
        assertEquals(100.0, corners()[1].first, 0.1)
        assertEquals(0.0, corners()[1].second, 0.1)
        // And back along the same street: the far end may not get lost
        repeat(10) { travel(100.0, 90 - it * 10.0) }
        assertEquals(4, track.count)
        assertEquals(100.0, corners()[2].second, 0.1)
        assertEquals(0.0, corners()[3].second, 0.1)
    }

    @Test
    fun theFarEndOfADeadEndStays() {
        repeat(11) { travel(it * 10.0) }
        repeat(5) { travel(90 - it * 10.0) }
        repeat(5) { travel(50.0, (it + 1) * 10.0) }
        val expected = listOf(0.0 to 0.0, 100.0 to 0.0, 50.0 to 0.0, 50.0 to 50.0)
        assertEquals(expected.size, track.count)
        corners().zip(expected).forEach { (corner, place) ->
            assertEquals(place.first, corner.first, 0.1)
            assertEquals(place.second, corner.second, 0.1)
        }
    }

    /** West is where the angles begin anew. */
    @Test
    fun aRoadToTheWestIsOneLineToo() {
        for (side in listOf(-0.4, 0.4)) {
            val corners = track.count
            repeat(100) { travel(it * -25.0, south = if (it % 2 == 0) 0.0 else side, step = if (it == 0) 100 else 1) }
            assertEquals(corners + 2, track.count)
        }
    }

    @Test
    fun everyPlaceIsNearTheLine() {
        val random = Random(1)
        var direction = 0.0
        var (east, south) = 0.0 to 0.0
        val places =
            List(5000) {
                // Straight on for a while, then a bend, a stop, or back
                direction += if (it % 60 < 12) random.nextDouble(-0.4, 0.6) else random.nextDouble(-0.01, 0.01)
                if (it % 900 == 0) direction += PI
                val speed = if (it % 300 < 40) 0.0 else 14.0
                east += speed * cos(direction)
                south += speed * sin(direction)
                (east + random.nextDouble(-1.0, 1.0) to south + random.nextDouble(-1.0, 1.0))
            }
        places.forEach { (e, s) -> travel(e, s) }
        val furthest = places.maxOf { (e, s) -> distance(e, s) }
        assertTrue(furthest < TRACK_TOLERANCE_M + 0.2, "$furthest m")
        assertTrue(track.count < 2000, "${track.count} corners")
    }

    @Test
    fun whoStandsStillAddsNothing() {
        repeat(3000) { travel(if (it % 2 == 0) 0.0 else 2.0, if (it % 3 == 0) 0.0 else 1.5) }
        assertEquals(1, track.count)
    }

    @Test
    fun aTimeWithoutPositionIsAGap() {
        travel(0.0)
        travel(20.0)
        travel(300.0, step = 15)
        assertEquals(listOf(true, false), (0..<track.count).map { track.starts[it] }, "still one line")
        travel(900.0, step = 16)
        travel(920.0)
        assertEquals(listOf(true, false, true, false), (0..<track.count).map { track.starts[it] })
        // The clock was set back
        travel(940.0, step = -3600)
        travel(960.0)
        assertEquals(6, track.count)
        assertTrue(track.starts[4])
    }

    @Test
    fun theLineDoesNotCrossTheWholeMapAtTheDateLine() {
        listOf(179.998, 179.999, -179.999, -179.998).forEachIndexed { i, lon ->
            scene.travel(0.0, lon, EpochNanos(i * 1_000_000_000L), 15.seconds)
        }
        assertEquals(listOf(true, false, true, false), (0..<track.count).map { track.starts[it] })
    }

    @Test
    fun aSnapshotStaysAsItWas() {
        travel(0.0)
        travel(20.0)
        val before = scene.snapshot().data.track
        val end = before.x[1]
        repeat(1000) { travel(20.0 + it, if (it % 2 == 0) 0.0 else 50.0) }
        assertEquals(2 to end, before.count to before.x[1])
        assertTrue(track.count > 900, "more than there was room for at first")
    }
}
