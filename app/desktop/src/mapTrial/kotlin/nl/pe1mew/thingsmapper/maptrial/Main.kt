// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.MapView
import nl.pe1mew.thingsmapper.map.RecentreButton
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.TouchScreen
import nl.pe1mew.thingsmapper.map.ZoomButtons
import nl.pe1mew.thingsmapper.map.touched
import java.awt.Dimension
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

private const val POINTS = 20_000
private const val WIDTH = 800
private const val HEIGHT = 480
private const val SECONDS = 10
private const val STREET_LEVEL = 16.0

/** Arguments: points (and as many lines), width, height, seconds per phase. */
fun main(args: Array<String>) {
    val given = args.map { it.toInt() }.iterator()
    val next = { default: Int -> if (given.hasNext()) given.next() else default }
    val points = next(POINTS)
    val width = next(WIDTH)
    val height = next(HEIGHT)
    val trial = Trial(points, next(SECONDS), ::println)
    // For comparing: -Dwithout=tiles,overlay,moving; -DtilePort and -DtileFolder take tiles from tile-server.py,
    // -Dstyle=GREY or NIGHT changes them; -DbyHand=60 measures nothing and lets you try the map for a minute
    val without = System.getProperty("without").orEmpty().split(',')
    val style = MapStyle.valueOf(System.getProperty("style") ?: "STANDARD")
    val sampler = if (System.getProperty("sample") != null) Sampler() else null
    val seconds = Integer.getInteger("byHand")
    val placement = if (seconds == null) WindowPlacement.Floating else WindowPlacement.Fullscreen
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(placement, size = DpSize(width.dp, height.dp)),
            undecorated = true,
            title = "Map trial",
        ) {
            // As the loader does: a picture that may still change is copied for every frame
            val synthetic = remember { SyntheticTiles { it.asSkiaBitmap().setImmutable() } }
            val port = Integer.getInteger("tilePort")
            val fromServer = remember { port?.let { httpTiles(it, System.getProperty("tileFolder"), style) } }
            val tiles = if ("tiles" in without) TileImages { null } else fromServer ?: synthetic
            MapView(trial.state, tiles, Modifier.fillMaxSize(), onGateway = { println("gateway $it") })
            if (seconds != null) ByHand(trial)
            LaunchedEffect(Unit) {
                if (seconds != null) {
                    delay(seconds.seconds)
                    exitApplication()
                }
                // A window manager may make it fit the screen, and then fewer pixels are measured
                window.minimumSize = Dimension(width, height)
                trial.run("${width}x$height, ${System.getProperty("os.arch")}", without)
                sampler?.report()
                exitApplication()
            }
        }
    }
}

/** Zoom buttons as on the kiosk, and two fingers on its touch display; says where the map went. */
@Composable
private fun ByHand(trial: Trial) {
    val state = trial.state
    LaunchedEffect(Unit) {
        state.camera = state.camera.zoomed(STREET_LEVEL)
        while (true) {
            trial.drive()
            delay(1.seconds)
        }
    }
    LaunchedEffect(Unit) { TouchScreen().fingers().collect(state::touched) }
    LaunchedEffect(Unit) {
        snapshotFlow { state.camera }.conflate().collect {
            val follows = if (state.following.isOn) "following" else "moved away"
            println("zoom %.2f at %.6f, %.6f, %s".format(it.zoom, it.x, it.y, follows))
            delay(1.seconds)
        }
    }
    val controls = Modifier.fillMaxSize().padding(end = 12.dp, bottom = 100.dp)
    Column(controls, Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.End) {
        RecentreButton(state, "Back to my position", size = 64.dp)
        ZoomButtons(state, "Zoom in", "Zoom out", size = 64.dp)
    }
}

/** Where the thread that draws spends its time; for a device without a profiler (`-Dsample=1`). */
private class Sampler {
    private val stacks = HashMap<String, Int>()
    private val thread =
        thread(isDaemon = true) {
            while (true) {
                Thread.sleep(PAUSE_MS)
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
                .take(SHOWN)
                .forEach { println("${it.value} ${it.key}") }
        }
    }

    private companion object {
        const val DEPTH = 9
        const val PAUSE_MS = 20L
        const val SHOWN = 14
    }
}
