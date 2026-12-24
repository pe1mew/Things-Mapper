// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.animation.core.FloatExponentialDecaySpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.round

private const val STEP_MS = 200
private const val GROUP_MS = 300

// In dp a second: a slower swipe does not glide, a faster one glides like this one, and here a glide ends
private const val LEAST_SPEED = 100f
private const val MOST_SPEED = 4000f
private const val END_SPEED = 30f

/** Only what the finger did in the last moment counts; a Raspberry Pi may see it at 15 places a second only. */
private const val RECENT_MS = 150L

/** The map in motion without a finger on it; another motion ends the one before. */
internal class Motion(
    private val state: MapState,
) {
    /** The finger that is on the map now. */
    val swipe = Swipe()
    private var job: Job? = null
    private var target: Double? = null
    private var glides = false

    /** To a next whole zoom level, at which the tiles are sharp; a call during that adds another one. */
    fun zoom(
        scope: CoroutineScope,
        levels: Int,
        at: Offset = state.camera.centre(),
    ) {
        val to = (round(target ?: state.camera.zoom) + levels).coerceIn(Camera.MIN_ZOOM, Camera.MAX_ZOOM)
        start(scope) {
            target = to
            val from = state.camera.zoom
            animate(0f, 1f, animationSpec = tween(STEP_MS)) { done, _ ->
                state.zoomTo(if (done < 1) from + (to - from) * done else to, at)
            }
            target = null
        }
        target = to
    }

    /** The group goes to the middle while it falls apart. */
    fun open(
        scope: CoroutineScope,
        group: Marker,
    ) = start(scope) {
        state.following.stop()
        val from = state.camera
        val to = state.cameraFor(group)
        val way = Offset(from.screenX(to.x, to.y).toFloat(), from.screenY(to.x, to.y).toFloat()) - from.centre()
        animate(0f, 1f, animationSpec = tween(GROUP_MS)) { done, _ ->
            val zoom = from.zoom + (to.zoom - from.zoom) * done
            val left = way * (1 - done)
            state.camera = to.copy(zoom = zoom).panned(left.x.toDouble(), left.y.toDouble())
        }
    }

    /** The map goes on after a swipe, slower and slower, unless the system has its animations switched off. */
    fun glide(
        scope: CoroutineScope,
        speed: Offset,
    ) {
        val density = state.camera.viewport.density
        val pixels = speed.getDistance()
        if (pixels < LEAST_SPEED * density) return
        start(scope) {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@start
            glides = true
            val way = speed / pixels
            var gone = 0f
            var latest = state.camera
            val slower = FloatExponentialDecaySpec(absVelocityThreshold = END_SPEED * density)
            animateDecay(0f, min(pixels, MOST_SPEED * density), slower) { now, _ ->
                // Something else has moved the map meanwhile, the re-centre control for example
                if (state.camera != latest) cancel()
                if (state.camera == latest) {
                    val by = way * (now - gone)
                    state.camera = latest.panned(by.x.toDouble(), by.y.toDouble())
                }
                gone = now
                latest = state.camera
            }
        }
    }

    /** A finger on the map stops the glide. */
    fun hold() {
        if (glides) job?.cancel()
    }

    private fun start(
        scope: CoroutineScope,
        motion: suspend CoroutineScope.() -> Unit,
    ) {
        job?.cancel()
        target = null
        glides = false
        job = scope.launch(block = motion)
    }
}

/** One finger, or the mouse, on its way over the map. */
internal class Swipe {
    private val places = ArrayDeque<Pair<Long, Offset>>()

    /** Whether it moves the map: a tap that trembles a little does not. */
    var isDrag = false

    fun clear() {
        places.clear()
        isDrag = false
    }

    fun add(
        ms: Long,
        at: Offset,
    ) {
        places += ms to at
        while (ms - places.first().first > RECENT_MS) places.removeFirst()
    }

    /** Pixels a second when it is lifted at [ms]; zero after it was held still. */
    fun speed(ms: Long): Offset {
        val recent = places.filter { ms - it.first <= RECENT_MS }
        if (!isDrag || recent.size < 2 || recent.first().first == ms) return Offset.Zero
        return (recent.last().second - recent.first().second) * (MS_PER_S / (ms - recent.first().first))
    }

    private companion object {
        const val MS_PER_S = 1000f
    }
}

internal fun Camera.centre() = Offset(viewport.width / 2f, viewport.height / 2f)
