// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import kotlin.math.log2
import kotlin.math.max

/** A finger on a touch display, in pixels of the screen; it keeps its [id] until it is lifted. */
public data class Finger(
    val id: Int,
    val x: Float,
    val y: Float,
)

/**
 * All fingers that are on the display now, from a platform whose windows get one of them only, as a mouse. Two of
 * them move and zoom the map, if the map also got that mouse: what lies over the map keeps its touches.
 */
public fun MapState.touched(fingers: List<Finger>) {
    val origin = pinch.origin
    val (before, now) = pinch.move(fingers) ?: return
    val centre = now.centre()
    val moved = centre - before.centre()
    pinched(moved, log2(now.distance() / before.distance()), centre - origin)
}

/** What is known of the fingers on a touch display; without [touched] it does nothing. */
internal class Pinch {
    /** The upper left corner of the map on the screen, and the lower right one. */
    var origin = Offset.Zero
    var end = Offset.Zero

    /** Whether a finger or a mouse button is down that the map has got. */
    var isPressed = false
        private set

    /** From the second finger until the next touch: the mouse that follows the first one means nothing. */
    var isActive = false
        private set

    /** Whether the window itself has had two fingers since the first one came. */
    var hadTwo = false
        private set

    private var fingers = emptyList<Finger>()

    /** So many fingers, or buttons of the mouse, are down in the window. */
    fun count(down: Int) {
        hadTwo = down > 1 || (down == 1 && hadTwo)
    }

    fun press() {
        isPressed = true
        if (fingers.isEmpty()) isActive = false
    }

    fun release() {
        isPressed = false
    }

    /** Two fingers, where they were and where they are now; null when there are no two on the map. */
    fun move(now: List<Finger>): Pair<List<Finger>, List<Finger>>? {
        val before = fingers.associateBy { it.id }
        fingers = now
        val stayed = now.filter { it.id in before && it.isOnMap() }.take(2)
        if (now.isNotEmpty() && now.none { it.id in before }) isActive = false
        if (!isPressed || stayed.size < 2) return null
        isActive = true
        return stayed.map { before.getValue(it.id) } to stayed
    }

    private fun Finger.isOnMap() = x >= origin.x && x < end.x && y >= origin.y && y < end.y
}

private fun List<Finger>.centre() = Offset((first().x + last().x) / 2, (first().y + last().y) / 2)

private fun List<Finger>.distance() = max(1f, Offset(first().x - last().x, first().y - last().y).getDistance())
