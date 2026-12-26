// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.MapView
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.TouchScreen
import nl.pe1mew.thingsmapper.map.touched
import java.awt.Dimension
import java.awt.Toolkit
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

private const val POINTS = 20_000
private const val WIDTH = 800
private const val HEIGHT = 480
private const val SECONDS = 10

/** Arguments: points (and as many lines), width, height, seconds per phase. */
fun main(args: Array<String>) {
    val given = args.map { it.toInt() }.iterator()
    val next = { default: Int -> if (given.hasNext()) given.next() else default }
    val points = next(POINTS)
    val width = next(WIDTH)
    val height = next(HEIGHT)
    val trial = Trial(points, next(SECONDS), ::println)
    // For comparing: -Dwithout=tiles,overlay,track,moving; -DtilePort and -DtileFolder take tiles from tile-server.py,
    // -Dstyle=GREY or NIGHT changes them; -DbyHand=60 measures nothing and lets you try the map for a minute
    val without = System.getProperty("without").orEmpty().split(',')
    val style = MapStyle.valueOf(System.getProperty("style") ?: "STANDARD")
    val sampler = if (System.getProperty("sample") != null) Sampler() else null
    val seconds = Integer.getInteger("byHand")
    // On a small display a window of its size would hang over the edge, and what is outside costs nothing to draw
    val isWhole = Toolkit.getDefaultToolkit().screenSize.run { this.width <= width && this.height <= height }
    val placement = if (seconds != null || isWhole) WindowPlacement.Fullscreen else WindowPlacement.Floating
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
            if (seconds != null) {
                ByHand(trial, report = ::println)
                LaunchedEffect(Unit) { TouchScreen().fingers().collect(trial.state::touched) }
            }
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
