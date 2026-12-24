// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import kotlin.math.log2

private const val ZOOM_PER_WHEEL_STEP = 0.5
private const val ZOOM_MS = 300

/** A drag moves the map; two fingers and the wheel zoom it around the place where they are. */
internal fun Modifier.mapGestures(state: MapState): Modifier =
    this
        .pointerInput(state) {
            detectTransformGestures { centre, pan, zoom, _ ->
                if (state.pinch.isActive) return@detectTransformGestures
                // After two fingers the last one still moves a little: that is no drag
                if (state.pinch.hadTwo) state.pinched(pan, log2(zoom), centre) else state.dragged(pan)
            }
        }.pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    state.pinch.count(event.changes.count { it.pressed })
                    when (event.type) {
                        PointerEventType.Scroll -> state.turned(event.changes.first())
                        PointerEventType.Press -> state.pinch.press()
                        PointerEventType.Release -> state.pinch.release()
                    }
                }
            }
        }

private fun MapState.turned(wheel: PointerInputChange) {
    zoomBy(-wheel.scrollDelta.y * ZOOM_PER_WHEEL_STEP, wheel.position)
}

/** A tap on the symbol of a gateway, or of a group, which the map then zooms in on (REQ-F-169). */
internal fun Modifier.gatewayTaps(
    state: MapState,
    onGateway: (Int) -> Unit,
): Modifier =
    composed {
        val scope = rememberCoroutineScope()
        val open = rememberUpdatedState(onGateway)
        pointerInput(state) {
            detectTapGestures { place ->
                val marker = if (state.pinch.isActive) null else state.markerAt(place)
                if (marker == null) return@detectTapGestures
                if (marker.isGroup) scope.launch { state.zoomInOn(marker) } else open.value(marker.gateways.first())
            }
        }
    }

/** The group goes to the middle while it falls apart. */
private suspend fun MapState.zoomInOn(group: Marker) {
    following.stop()
    val from = camera
    val to = cameraFor(group)
    val way = Offset(from.screenX(to.x, to.y).toFloat(), from.screenY(to.x, to.y).toFloat()) - from.centre()
    animate(0f, 1f, animationSpec = tween(ZOOM_MS)) { done, _ ->
        val zoom = from.zoom + (to.zoom - from.zoom) * done
        val left = way * (1 - done)
        camera = to.copy(zoom = zoom).panned(left.x.toDouble(), left.y.toDouble())
    }
}

private fun Camera.centre() = Offset(viewport.width / 2f, viewport.height / 2f)
