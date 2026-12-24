// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.round

private const val ZOOM_MS = 200

// In dp for a button of 48 dp, as drawn in design/gui
private const val BUTTON = 48f
private const val ARM = 8f
private const val STROKE = 1.8f
private const val TARGET = 6f
private const val TICK = 10f
private val GAP = 8.dp

/**
 * *Plus* and *minus* for the map (REQ-F-060), one above the other, in the colours of the map. Their names, for a
 * screen reader, come from the application, which has the translations.
 */
@Composable
public fun ZoomButtons(
    state: MapState,
    zoomIn: String,
    zoomOut: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val scope = rememberCoroutineScope()
    val steps = remember(state, scope) { ZoomSteps(state, scope) }
    Column(modifier, Arrangement.spacedBy(GAP)) {
        ZoomButton(zoomIn, state, size, isPlus = true) { steps.go(1) }
        ZoomButton(zoomOut, state, size, isPlus = false) { steps.go(-1) }
    }
}

/** Brings the map back to what it follows; there only after the user has dragged it away (FDS-8.4). */
@Composable
public fun RecentreButton(
    state: MapState,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    if (state.following.isOn) return
    MapButton(name, state, modifier.size(size), state.following::resume) { colour, dp ->
        drawCircle(colour, TARGET * dp, style = Stroke(STROKE * dp))
        for (way in listOf(Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f), Offset(0f, -1f))) {
            drawLine(colour, center + way * (TARGET * dp), center + way * (TICK * dp), STROKE * dp, StrokeCap.Round)
        }
    }
}

@Composable
private fun ZoomButton(
    name: String,
    state: MapState,
    size: Dp,
    isPlus: Boolean,
    onClick: () -> Unit,
) {
    val zoom = state.camera.zoom
    val isEnabled = if (isPlus) zoom < Camera.MAX_ZOOM else zoom > Camera.MIN_ZOOM
    MapButton(name, state, Modifier.size(size), onClick.takeIf { isEnabled }) { colour, dp ->
        val (across, down) = Offset(ARM * dp, 0f) to Offset(0f, ARM * dp)
        drawLine(colour, center - across, center + across, STROKE * dp, StrokeCap.Round)
        if (isPlus) drawLine(colour, center - down, center + down, STROKE * dp, StrokeCap.Round)
    }
}

/** A round control; disabled without [onClick]. The [icon] gets its colour and the pixels per dp of a 48 dp button. */
@Composable
private fun MapButton(
    name: String,
    state: MapState,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    icon: DrawScope.(Color, Float) -> Unit,
) {
    val colours = state.colours
    val look = modifier.clip(CircleShape).background(colours.surface)
    Canvas(
        look
            .border(1.dp, colours.neutral, CircleShape)
            .clickable(onClick != null, role = Role.Button) { onClick?.invoke() }
            .semantics { contentDescription = name },
    ) { icon(if (onClick != null) colours.outline else colours.neutral, this.size.width / BUTTON) }
}

/** Goes to the next whole zoom level, at which the tiles are sharp; a tap during that adds another one. */
private class ZoomSteps(
    private val state: MapState,
    private val scope: CoroutineScope,
) {
    private var target: Double? = null
    private var job: Job? = null

    fun go(levels: Int) {
        val to = (round(target ?: state.camera.zoom) + levels).coerceIn(Camera.MIN_ZOOM, Camera.MAX_ZOOM)
        target = to
        job?.cancel()
        job =
            scope.launch {
                val from = state.camera.zoom
                animate(0f, 1f, animationSpec = tween(ZOOM_MS)) { done, _ ->
                    state.camera = state.camera.zoomed(if (done < 1) from + (to - from) * done else to)
                }
                target = null
            }
    }
}
