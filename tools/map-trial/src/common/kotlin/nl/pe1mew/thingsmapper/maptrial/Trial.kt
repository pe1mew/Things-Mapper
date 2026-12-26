// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// The numbers below only make up a scene and move it
@file:Suppress("MagicNumber")

package nl.pe1mew.thingsmapper.maptrial

import androidx.compose.runtime.withFrameNanos
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel.GPS
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapLayers
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.Viewport
import nl.pe1mew.thingsmapper.map.WebMercator
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val ZOOM = 13.0
private const val NANOS = 1e9
private const val MEGA = 1e6

/** Moves the map through fixed phases and reports the frame rate of each: the same on every device (TC-P-03). */
class Trial(
    private val points: Int,
    private val seconds: Int,
    private val report: (String) -> Unit,
) {
    val state = MapState(syntheticScene(points), Camera.at(LAT, LON, ZOOM, Viewport(1, 1)))
    private val random = Random(2)

    /** Runs around the circle once in 5 s. */
    private var turn = 0.0

    /** The latest point of [uplink], and its final place. */
    private var provisional: Triple<Int, Double, Double>? = null

    /** How far a drag of 360 dp a second moves the map until the next frame: as far on every device. */
    private var step = 0.0

    /** For comparing, [without] leaves out `overlay`, `track` or `moving`. */
    suspend fun run(
        device: String,
        without: List<String> = emptyList(),
    ) {
        // The first frame has a time of its own when the graphics chip draws
        repeat(2) { withFrameNanos { } }
        report("$points points and lines, a track of ${state.scene.trackCount} corners, $device")
        if ("overlay" in
            without
        ) {
            state.layers = MapLayers(points = false, lines = false, gateways = false, track = false)
        }
        if ("track" in without) state.layers = MapLayers(track = false)
        phase("first seconds, still") { it }
        phase("still, 5 uplinks a second", uplinks = true) { it }
        phase("still, every frame drawn") { it.copy(x = it.x + 1e-12) }
        if ("moving" !in without) {
            phase("pan") { it.panned(-step * cos(turn), step * sin(turn)) }
            phase("zoom") { it.zoomed(ZOOM + 1.5 * sin(turn)) }
            phase("pan, 5 uplinks a second", uplinks = true) { it.panned(-step * cos(turn), 0.0) }
            state.camera = state.camera.zoomed(16.0)
            phase("follow at 100 km/h", uplinks = true, drives = true) { it }
            phase("bends, north up", uplinks = true, drives = true, bends = true) { it }
            state.following.turns = true
            phase("bends, map turning", uplinks = true, drives = true, bends = true) { it }
            state.following.turns = false
        }
        report("drawn: ${state.camera.viewport.run { "$width x $height at $density" }}; ${memory()}")
    }

    /** Seconds under way, and the direction of the road in degrees. */
    private var driven = 0
    private var road = 45.0

    /**
     * Another second at 100 km/h, or with [bends] at 50 km/h: 10 s straight on, a bend of 90 degrees in 6 s, and so
     * on. The accuracy changes, and the direction trembles by 2 degrees, as that of a receiver does.
     */
    fun drive(bends: Boolean = false) {
        val from =
            state.position ?: state.camera.run { Fix(EpochNanos(0), WebMercator.lat(y), WebMercator.lon(x), GPS) }
        val speed = (if (bends) 50 else 100) / 3.6
        if (bends && driven++ % 16 >= 10) road += if (driven / 16 % 2 == 0) 15.0 else -15.0
        val lon = from.lon + speed * sin(road * PI / 180) / (111_320 * cos(from.lat * PI / 180))
        state.position =
            from.copy(
                lat = from.lat + speed * cos(road * PI / 180) / 111_320,
                lon = lon,
                bearing = (road + random.nextDouble(-2.0, 2.0)).mod(360.0),
                speed = speed,
                accuracyM = 5 + 20 * random.nextDouble(),
            )
    }

    /** To tap on: every 300 m of the straight road one gateway, or three so close together that they share a symbol. */
    fun addGatewaysAlongTheRoad() {
        repeat(20) { i ->
            val lat = LAT + 0.0019 * (i + 1)
            val lon = LON + 0.0031 * (i + 1) + 0.0008
            repeat(if (i % 2 == 0) 1 else 3) { state.scene.addGateway(lat, lon + 0.00005 * it, "road-$i-$it") }
        }
        state.changed()
    }

    /** A position of a receiver; under way each brings a point, with a line to one of five gateways near the start. */
    fun arrive(fix: Fix) {
        if (state.position == null) {
            state.camera = state.camera.zoomed(16.0)
            nearby =
                List(5) { i ->
                    val angle = 2 * PI * i / 5
                    state.scene.addGateway(fix.lat + 0.004 * cos(angle), fix.lon + 0.006 * sin(angle), "start-$i")
                }
        }
        state.position = fix
        if ((fix.speed ?: 0.0) < 1) return
        val level = LevelClass.entries[driven % LevelClass.entries.size]
        val point = state.scene.addPoint(fix.lat, fix.lon, level)
        state.scene.addLine(point, nearby[driven++ % nearby.size], level)
        state.changed()
    }

    private var nearby = emptyList<Int>()

    /** A measurement at a projected place, a little beside the drive; the one before gets its final place. */
    fun uplink() {
        val at = state.position ?: return
        provisional?.let { (point, lat, lon) -> state.scene.settle(point, lat, lon) }
        val point = state.scene.addPoint(at.lat + 0.0004, at.lon, LevelClass.RED, provisional = true)
        state.scene.addLine(point, 0, LevelClass.RED)
        provisional = Triple(point, at.lat, at.lon)
        state.changed()
    }

    private suspend fun phase(
        name: String,
        uplinks: Boolean = false,
        drives: Boolean = false,
        bends: Boolean = false,
        move: (Camera) -> Camera,
    ) {
        val times = ArrayList<Long>()
        val covered = ArrayList<Double>()
        val drawings = state.drawings
        val cpu = cpuSeconds()
        val start = withFrameNanos { it }
        var last = start
        var uplink = start
        var fix = 0L
        while (last - start < seconds * NANOS) {
            turn = (last - start) / NANOS * 2 * PI / 5
            state.camera = move(state.camera)
            if (drives && last - fix > NANOS) {
                fix = last
                drive(bends)
            }
            if (uplinks && last - uplink > NANOS / 5) {
                uplink = last
                state.scene.addMeasurement(random, state.camera)
                state.changed()
            }
            val now = withFrameNanos { it }
            covered += state.covered
            times += now - last
            step = 360.0 * state.camera.viewport.density * (now - last) / NANOS
            last = now
        }
        times.sort()
        val fps = times.size / ((last - start) / NANOS)
        val p95 = times[times.size * 95 / 100] / MEGA
        val result =
            "%-24s %5.1f fps, 95 %% within %4.0f ms, longest %4.0f ms; points and lines on %3.0f %% of the map, " +
                "at least %3.0f %%, drawn %4.1f times a second; %3.0f %% of a core, %3.0f MB"
        val drawn = (state.drawings - drawings) / ((last - start) / NANOS)
        val load = 100 * (cpuSeconds() - cpu) / ((last - start) / NANOS)
        val share = covered.map { it * 100 }
        val worst = times.last() / MEGA
        report(result.format(name, fps, p95, worst, share.average(), share.min(), drawn, load, residentMb()))
    }
}

private fun memory(): String {
    val room = Runtime.getRuntime().totalMemory() / MEGA
    val heap = room - Runtime.getRuntime().freeMemory() / MEGA
    return "heap %.0f of %.0f MB, at most %.0f MB resident".format(heap, room, status("VmHWM"))
}

private fun residentMb() = status("VmRSS")

/** In MB, from Linux and Android; 0 elsewhere. */
private fun status(name: String): Double {
    val lines = File("/proc/self/status").takeIf { it.exists() }?.readLines().orEmpty()
    val line = lines.firstOrNull { it.startsWith(name) } ?: return 0.0
    return line.filter { it.isDigit() }.toDouble() / 1000
}

/** Processor time of the whole program, counted by the system in 1/100 s; 0 where there is no such count. */
private fun cpuSeconds(): Double {
    val stat = File("/proc/self/stat").takeIf { it.exists() }?.readText() ?: return 0.0
    // After the name, which may hold spaces, user and system time are the 12th and 13th value
    val values = stat.substringAfterLast(") ").split(' ')
    return (values[11].toDouble() + values[12].toDouble()) / 100
}
