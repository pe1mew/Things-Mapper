// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.ui.StartFailed
import nl.pe1mew.thingsmapper.ui.ThingsMapperApp
import kotlin.concurrent.thread
import kotlin.system.exitProcess
import org.jetbrains.skia.Image as SkiaImage

private val surface = Color(0xFF121417)
private val onSurface = Color(0xFFE6E8EB)
private const val WRONG_ARGUMENT = 2

fun main(args: Array<String>) {
    val options =
        try {
            Options.parse(args.toList())
        } catch (e: IllegalArgumentException) {
            System.err.println("thingsmapper: ${e.message}") // no text
            exitProcess(WRONG_ARGUMENT)
        }
    // Before anything that needs a display: the install test of the package runs without one
    if (options.showsVersion) {
        println(BuildInfo)
        return
    }
    val start = Start(options)
    // When the system ends the app, by SIGTERM; also after the last window (FDS-2.5)
    Runtime.getRuntime().addShutdownHook(thread(start = false) { start.close() })
    // While the window comes: together they take seconds on a Raspberry Pi 3B (TDS-9.3)
    val opening = CoroutineScope(Dispatchers.IO).async { start.run() }
    application {
        val scope = rememberCoroutineScope()
        val icon = remember { loadIcon() }
        var state by remember { mutableStateOf<Started>(Started.Busy) }
        LaunchedEffect(Unit) { state = opening.await() }
        val app = (state as? Started.Ready)?.app
        // As with *Exit* on the kiosk, a session is stopped first (TDS-9.3)
        val close: () -> Unit = {
            scope.launch {
                app?.mapper?.sessions?.stop()
                exitApplication()
            }
        }
        MapperWindow(options.isKiosk || app?.shell?.isKiosk == true, icon, close) {
            when (val now = state) {
                Started.Busy -> Opening(icon)
                is Started.Ready -> Ready(now.app)
                is Started.Failed -> StartFailed(now.reason, isSystemInDarkTheme())
            }
        }
    }
    // Threads of the libraries would keep the process
    exitProcess(0)
}

/**
 * The kiosk has the whole screen, without the frame of the desktop: with one, the content is too small by the size of
 * that frame. A window cannot lose its frame, so it is another window when only the settings file tells of the kiosk.
 */
@Composable
private fun MapperWindow(
    isKiosk: Boolean,
    icon: Painter,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) = key(isKiosk) {
    val placement = if (isKiosk) WindowPlacement.Fullscreen else WindowPlacement.Floating
    Window(
        onCloseRequest = onClose,
        state = rememberWindowState(placement, size = DpSize(800.dp, 480.dp)),
        title = "Things Mapper", // no text
        icon = icon,
        undecorated = isKiosk,
    ) { content() }
}

@Composable
private fun Ready(app: DesktopApp) = ThingsMapperApp(app.shell, isSystemInDarkTheme())

/** While the files open; on a Raspberry Pi that takes a few seconds. */
@Composable
private fun Opening(icon: Painter) {
    Column(
        modifier = Modifier.fillMaxSize().background(surface),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(icon, contentDescription = null, modifier = Modifier.size(128.dp))
        BasicText(BuildInfo.toString(), style = TextStyle(color = onSurface, fontSize = 18.sp))
    }
}

private fun loadIcon(): Painter {
    val file = "/thingsmapper.png" // no text
    val png = checkNotNull(BuildInfo::class.java.getResourceAsStream(file)).use { it.readBytes() }
    return BitmapPainter(SkiaImage.makeFromEncoded(png).toComposeImageBitmap())
}
