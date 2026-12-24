// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.MapView

private const val POINTS = 20_000
private const val SECONDS = 10

/**
 * Runs the trial once and then shows the result, which is also in the log under the tag `MapTrial`.
 * The extras `points`, `seconds` and `without` (`overlay,moving`) change it. With `tilePort` the tiles come from
 * `tile-server.py` on the computer, after `adb reverse tcp:<port> tcp:<port>`, and `style`
 * (`GREY`, `NIGHT`) changes them. With `byHand` it measures nothing and lets you try the map,
 * which turns with the direction of travel with `turns`. *Map by hand* and *Map drive*, with the receiver of the
 * phone, have icons of their own. `orientation` 0 and 8 are the two sideways ones, 1 is upright.
 */
class TrialActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedOrientation = intent.getIntExtra("orientation", requestedOrientation)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val icon = intent.component?.shortClassName
        val isDrive = icon == ".Drive"
        val isByHand = icon == ".ByHand" || intent.getBooleanExtra("byHand", false)
        val isMeasuring = !isDrive && !isByHand
        val lines = mutableListOf<String>()
        val trial =
            Trial(
                intent.getIntExtra("points", if (isMeasuring) POINTS else 0),
                intent.getIntExtra("seconds", SECONDS),
            ) {
                lines += it
                Log.i("MapTrial", it)
            }
        val without = intent.getStringExtra("without").orEmpty().split(',')
        val device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"
        setContent {
            var tapped by remember { mutableStateOf("Tap a gateway") }
            var result by remember { mutableStateOf("") }
            val port = intent.getIntExtra("tilePort", 0)
            val style = MapStyle.valueOf(intent.getStringExtra("style") ?: "STANDARD")
            val tiles =
                remember {
                    if (port > 0) httpTiles(port, "$cacheDir/tiles", style) else SyntheticTiles { it.prepareToDraw() }
                }
            Box(Modifier.fillMaxSize()) {
                MapView(trial.state, tiles, Modifier.fillMaxSize(), onGateway = {
                    tapped = "Gateway $it tapped"
                    Log.i("MapTrial", tapped)
                })
                if (isDrive) Drive(trial)
                if (isByHand) BasicText(tapped, Modifier.safeDrawingPadding().background(Color.White).padding(12.dp))
                if (isByHand) ByHand(trial, intent.getBooleanExtra("turns", false)) { Log.i("MapTrial", it) }
                if (result.isNotEmpty()) {
                    BasicText(result, Modifier.safeDrawingPadding().background(Color.White).padding(12.dp))
                }
            }
            LaunchedEffect(Unit) {
                if (!isMeasuring) return@LaunchedEffect
                trial.run(device, without)
                result = lines.joinToString("\n")
                Log.i("MapTrial", "done")
            }
        }
    }
}
