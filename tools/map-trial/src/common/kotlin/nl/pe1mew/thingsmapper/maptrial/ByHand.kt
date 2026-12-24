// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.RecentreButton
import nl.pe1mew.thingsmapper.map.ZoomButtons
import kotlin.time.Duration.Companion.seconds

private const val STREET_LEVEL = 16.0

/**
 * A drive with an uplink each second, to try the map with; [report] says where the map went. With [turns] there are
 * bends, and the map turns along.
 */
@Composable
fun ByHand(
    trial: Trial,
    turns: Boolean = false,
    report: (String) -> Unit,
) {
    val state = trial.state
    LaunchedEffect(Unit) {
        state.camera = state.camera.zoomed(STREET_LEVEL)
        state.following.turns = turns
        trial.addGatewaysAlongTheRoad()
        while (true) {
            trial.drive(bends = turns)
            trial.uplink()
            delay(1.seconds)
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { state.camera }.conflate().collect {
            val follows = if (state.following.isOn) "following" else "moved away"
            report("zoom %.2f at %.6f, %.6f, turned %.0f, %s".format(it.zoom, it.x, it.y, it.rotationDeg, follows))
            delay(1.seconds)
        }
    }
    Controls(state)
}

/** The controls that the apps have too, clear of the bars and the buttons of the system, upright and sideways. */
@Composable
fun Controls(state: MapState) {
    val controls = Modifier.fillMaxSize().safeDrawingPadding().padding(end = 12.dp, bottom = 52.dp)
    Column(controls, Arrangement.spacedBy(8.dp, Alignment.Bottom), Alignment.End) {
        RecentreButton(state, "Back to my position", size = 64.dp)
        ZoomButtons(state, "Zoom in", "Zoom out", size = 64.dp)
    }
}
