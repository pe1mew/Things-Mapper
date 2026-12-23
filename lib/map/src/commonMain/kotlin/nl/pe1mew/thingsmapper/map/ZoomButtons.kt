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
import androidx.compose.ui.graphics.StrokeCap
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
private const val ICON_SHARE = 0.17f
private const val STROKE_SHARE = 0.035f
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

@Composable
private fun ZoomButton(
    name: String,
    state: MapState,
    size: Dp,
    isPlus: Boolean,
    onClick: () -> Unit,
) {
    val colours = state.colours
    val zoom = state.camera.zoom
    val isEnabled = if (isPlus) zoom < Camera.MAX_ZOOM else zoom > Camera.MIN_ZOOM
    val look =
        Modifier
            .size(
                size,
            ).clip(CircleShape)
            .background(colours.surface)
            .border(1.dp, colours.neutral, CircleShape)
    Canvas(
        look
            .clickable(isEnabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
    ) {
        val arm = this.size.width * ICON_SHARE
        val stroke = this.size.width * STROKE_SHARE
        val colour = if (isEnabled) colours.outline else colours.neutral
        val (across, down) = Offset(arm, 0f) to Offset(0f, arm)
        drawLine(colour, center - across, center + across, stroke, StrokeCap.Round)
        if (isPlus) drawLine(colour, center - down, center + down, stroke, StrokeCap.Round)
    }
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
