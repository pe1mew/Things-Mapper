// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// The numbers below only make up a scene and move it
@file:Suppress("MagicNumber")

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapLayers
import nl.pe1mew.thingsmapper.map.MapScene
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.MapView
import nl.pe1mew.thingsmapper.map.PointLook
import nl.pe1mew.thingsmapper.map.TileId
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.Viewport
import java.awt.Dimension
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.system.exitProcess

private const val LAT = 52.0
private const val LON = 5.0
private const val ZOOM = 13.0
private const val GATEWAYS = 200
private const val NANOS = 1e9
private const val MILLIS = 1e3

/** Arguments: points (and as many lines), width, height, seconds per phase. */
fun main(args: Array<String>) {
    val given = args.map { it.toInt() }
    val points = given.getOrElse(0) { 20_000 }
    val width = given.getOrElse(1) { 800 }
    val height = given.getOrElse(2) { 480 }
    val seconds = given.getOrElse(3) { 10 }
    val state = MapState(syntheticScene(points), Camera.at(LAT, LON, ZOOM, Viewport(width, height)))
    // For comparing: -Dwithout=tiles,overlay,moving
    val without = System.getProperty("without").orEmpty().split(',')
    val sampler = if (System.getProperty("sample") != null) Sampler() else null
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(width.dp, height.dp)),
            undecorated = true,
            title = "Map trial",
        ) {
            val synthetic = remember { SyntheticTiles() }
            val tiles = if ("tiles" in without) TileImages { null } else synthetic
            MapView(state, tiles, Modifier.fillMaxSize())
            LaunchedEffect(Unit) {
                // A window manager may make it fit the screen, and then fewer pixels are measured
                window.minimumSize = Dimension(width, height)
                // The first frame has a time of its own when the graphics chip draws
                repeat(2) { withFrameNanos { } }
                val trial = Trial(state, seconds)
                println("$points points and lines, ${width}x$height, ${System.getProperty("os.arch")}")
                if ("overlay" in without) state.layers = MapLayers(points = false, lines = false, gateways = false)
                trial.phase("first seconds, still") { it }
                trial.phase("still, every frame drawn") { it.copy(x = it.x + 1e-12) }
                if ("moving" in without) exitProcess(0)
                trial.phase("pan") { it.panned(-6.0 * cos(trial.turn), 6.0 * sin(trial.turn)) }
                trial.phase("zoom") { it.zoomed(ZOOM + 1.5 * sin(trial.turn)) }
                trial.phase("pan, 5 uplinks a second", uplinks = true) { it.panned(-6.0 * cos(trial.turn), 0.0) }
                println("drawn: ${state.camera.viewport.run { "$width x $height at $density" }}; ${memory()}")
                sampler?.report()
                exitApplication()
            }
        }
    }
}

private class Trial(
    private val state: MapState,
    private val seconds: Int,
) {
    /** Runs around the circle once in 5 s. */
    var turn = 0.0
        private set

    private val random = Random(2)

    suspend fun phase(
        name: String,
        uplinks: Boolean = false,
        move: (Camera) -> Camera,
    ) {
        val times = ArrayList<Long>()
        val start = withFrameNanos { it }
        var last = start
        var uplink = start
        while (last - start < seconds * NANOS) {
            turn = (last - start) / NANOS * 2 * PI / 5
            state.camera = move(state.camera)
            if (uplinks && last - uplink > NANOS / 5) {
                uplink = last
                state.scene.addMeasurement(random, state.camera)
                state.changed()
            }
            val now = withFrameNanos { it }
            times += now - last
            last = now
        }
        times.sort()
        val fps = times.size / ((last - start) / NANOS)
        val p95 = times[times.size * 95 / 100] / 1e6
        println(
            "%-26s %5.1f fps, 95 %% of the frames within %5.0f ms, longest %5.0f ms".format(
                name,
                fps,
                p95,
                times.last() / 1e6,
            ),
        )
    }
}

private fun syntheticScene(points: Int): MapScene {
    val random = Random(1)
    val scene = MapScene()
    repeat(GATEWAYS) { scene.addGateway(LAT + random.nextDouble(-0.1, 0.1), LON + random.nextDouble(-0.16, 0.16)) }
    var lat = LAT
    var lon = LON
    repeat(points) { i ->
        lat += random.nextDouble(-0.0006, 0.0006) + (LAT - lat) * 0.0005
        lon += random.nextDouble(-0.001, 0.001) + (LON - lon) * 0.0005
        val level = LevelClass.entries[random.nextInt(LevelClass.entries.size)]
        val look = if (i % 10 == 0) PointLook.entries[i / 10 % PointLook.entries.size] else PointLook.LIVE
        val point = scene.addPoint(lat, lon, level, look)
        scene.addLine(point, random.nextInt(GATEWAYS), level)
    }
    return scene
}

private fun MapScene.addMeasurement(
    random: Random,
    camera: Camera,
) {
    val level = LevelClass.entries[random.nextInt(LevelClass.entries.size)]
    val lat =
        nl.pe1mew.thingsmapper.map.WebMercator
            .lat(camera.y)
    val lon =
        nl.pe1mew.thingsmapper.map.WebMercator
            .lon(camera.x)
    val point = addPoint(lat, lon, level)
    val gateway = random.nextInt(GATEWAYS)
    addLine(point, gateway, level)
    latest(mapOf(gateway to level))
}

/** Tiles drawn here: a measurement must not load the servers of OpenStreetMap. */
private class SyntheticTiles : TileImages {
    private val images = List(4) { draw(it) }

    override fun image(id: TileId): ImageBitmap = images[(id.x % 2) + 2 * (id.y % 2)]

    private fun draw(seed: Int): ImageBitmap {
        val random = Random(seed)
        val image = ImageBitmap(256, 256)
        val canvas = Canvas(image)
        canvas.drawRect(Rect(0f, 0f, 256f, 256f), Paint().apply { color = Color(0xFFEEF1F4) })
        val road = Paint().apply { color = Color(0xFFC7CCD1) }
        repeat(12) {
            road.strokeWidth = 1f + random.nextInt(4)
            canvas.drawLine(random.nextOffset(), random.nextOffset(), road)
        }
        // As the loader does: a picture that may still change is copied for every frame
        image.asSkiaBitmap().setImmutable()
        return image
    }

    private fun Random.nextOffset() = Offset(nextFloat() * 256, nextFloat() * 256)
}

private fun memory(): String {
    val heap = Runtime.getRuntime().run { totalMemory() - freeMemory() } / MILLIS / MILLIS
    val status = File("/proc/self/status").takeIf { it.exists() }?.readLines().orEmpty()
    return "heap %.0f MB; %s".format(
        heap,
        status
            .filter {
                it.startsWith("VmRSS") || it.startsWith("VmHWM")
            }.joinToString("; "),
    )
}

/** Where the thread that draws spends its time; for a device without a profiler (`-Dsample=1`). */
private class Sampler {
    private val stacks = HashMap<String, Int>()
    private val thread =
        thread(isDaemon = true) {
            while (true) {
                Thread.sleep(20)
                val awt =
                    Thread.getAllStackTraces().entries.firstOrNull { it.key.name == "AWT-EventQueue-0" } ?: continue
                val names = awt.value.map { it.className.substringAfterLast('.') + "." + it.methodName }
                val waiting = names.firstOrNull()?.startsWith("Unsafe.park") != false
                val stack = if (waiting) "waiting" else names.take(DEPTH).joinToString(" < ")
                synchronized(stacks) { stacks.merge(stack, 1, Int::plus) }
            }
        }

    fun report() {
        thread.interrupt()
        synchronized(stacks) {
            stacks.entries
                .sortedByDescending { it.value }
                .take(14)
                .forEach { println("${it.value} ${it.key}") }
        }
    }

    private companion object {
        const val DEPTH = 9
    }
}
