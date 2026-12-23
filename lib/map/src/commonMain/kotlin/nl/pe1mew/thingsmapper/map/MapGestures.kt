// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.log2

private const val ZOOM_PER_WHEEL_STEP = 0.5

/** A drag moves the map; two fingers and the wheel zoom it around the place where they are. */
internal fun Modifier.mapGestures(state: MapState): Modifier =
    this
        .pointerInput(state) {
            detectTransformGestures { centre, pan, zoom, _ ->
                val at = state.camera.panned(pan.x.toDouble(), pan.y.toDouble())
                state.camera = at.zoomed(at.zoom + log2(zoom), centre.x.toDouble(), centre.y.toDouble())
            }
        }.pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type != PointerEventType.Scroll) continue
                    val change = event.changes.first()
                    val zoom = state.camera.zoom - change.scrollDelta.y * ZOOM_PER_WHEEL_STEP
                    val at = change.position
                    state.camera = state.camera.zoomed(zoom, at.x.toDouble(), at.y.toDouble())
                }
            }
        }
