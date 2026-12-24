// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlin.math.log2
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private const val ZOOM_PER_WHEEL_STEP = 0.5

/** Two taps within this time and this distance, in dp, are a double tap. */
private val DOUBLE_TAP = 400.milliseconds
private const val DOUBLE_TAP_REACH = 40f

/** A drag moves the map, which glides on after a swipe; two fingers and the wheel zoom it around their place. */
internal fun Modifier.mapGestures(
    state: MapState,
    scope: CoroutineScope,
): Modifier =
    this
        .pointerInput(state) {
            detectTransformGestures { centre, pan, zoom, _ ->
                if (state.pinch.isActive) return@detectTransformGestures
                // After two fingers the last one still moves a little: that is no drag
                if (state.pinch.hadTwo) {
                    state.pinched(pan, log2(zoom), centre)
                } else {
                    state.motion.swipe.isDrag = true
                    state.dragged(pan)
                }
            }
        }.pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    state.pinch.count(event.changes.count { it.pressed })
                    when (event.type) {
                        PointerEventType.Scroll -> state.turned(event.changes.first())
                        PointerEventType.Press -> state.pressed()
                        PointerEventType.Release -> state.pinch.release()
                    }
                    state.motion.swipe
                        .follow(event, state)
                        ?.let { state.motion.glide(scope, it) }
                }
            }
        }

private fun MapState.pressed() {
    pinch.press()
    motion.hold()
}

private fun MapState.turned(wheel: PointerInputChange) {
    zoomBy(-wheel.scrollDelta.y * ZOOM_PER_WHEEL_STEP, wheel.position)
}

/** The speed of the finger when this event lifts it. */
private fun Swipe.follow(
    event: PointerEvent,
    state: MapState,
): Offset? {
    val finger = event.changes.first()
    if (state.pinch.isActive || state.pinch.hadTwo || event.type == PointerEventType.Press) clear()
    if (finger.pressed && !state.pinch.hadTwo) add(finger.uptimeMillis, finger.position)
    if (event.type != PointerEventType.Release) return null
    return speed(finger.uptimeMillis).also { clear() }
}

/**
 * A tap on the symbol of a gateway, or of a group, which the map then zooms in on (REQ-F-169); two taps elsewhere
 * zoom in there. The first one does not wait for a second, so that a gateway answers at once.
 */
internal fun Modifier.mapTaps(
    state: MapState,
    scope: CoroutineScope,
    onGateway: (Int) -> Unit,
): Modifier =
    composed {
        val open = rememberUpdatedState(onGateway)
        pointerInput(state) {
            var first: Pair<TimeSource.Monotonic.ValueTimeMark, Offset>? = null
            detectTapGestures { place ->
                if (state.pinch.isActive) return@detectTapGestures
                val marker = state.markerAt(place)
                val isSecond =
                    first?.let { (time, at) ->
                        time.elapsedNow() < DOUBLE_TAP && (place - at).getDistance() < DOUBLE_TAP_REACH * density
                    } ?: false
                first = if (isSecond || marker != null) null else TimeSource.Monotonic.markNow() to place
                when {
                    marker == null -> if (isSecond) state.motion.zoom(scope, 1, place)
                    marker.isGroup -> state.motion.open(scope, marker)
                    else -> open.value(marker.gateways.first())
                }
            }
        }
    }
