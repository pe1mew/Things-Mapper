// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Image as SkiaImage

private val surface = Color(0xFF121417)
private val onSurface = Color(0xFFE6E8EB)

fun main(args: Array<String>) {
    // Before anything that needs a display: the install test of the package runs without one
    if ("--version" in args) { // no text
        println(BuildInfo)
        return
    }
    application {
        val icon = remember { loadIcon() }
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(800.dp, 480.dp)),
            title = "Things Mapper", // no text
            icon = icon,
        ) {
            BareWindow(icon)
        }
    }
}

/** Placeholder until the screens of the library `ui` exist (WP-2.10). */
@Composable
private fun BareWindow(icon: Painter) {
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
