// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.round
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** A point goes from its projected place to the final one in this time (FDS-8.6, SCR-02). */
private val SLIDE = 200.milliseconds

/** A point on its way to its final place, in world coordinates. */
internal class Slide(
    val fromX: Double,
    val fromY: Double,
    val toX: Double,
    val toY: Double,
    private val start: TimeMark,
) {
    /** From 0 to 1; for a system that shows animations [scale] times as slow, and with 0 not at all. */
    fun done(scale: Float): Double =
        if (scale > 0) (start.elapsedNow() / (SLIDE * scale.toDouble())).coerceIn(0.0, 1.0) else 1.0
}

/**
 * The points on their way. They go by the clock and not by frames: with the display off there are no frames, and
 * points keep coming.
 */
internal class Slides {
    var clock: TimeSource = TimeSource.Monotonic
    private val all = mutableMapOf<Int, Slide>()

    val isEmpty get() = all.isEmpty()

    /** How far this point has gone, 0 for one that has not left yet. */
    fun done(
        point: Int,
        scale: Float,
    ): Double = all[point]?.done(scale) ?: 0.0

    fun of(point: Int): Slide? = all[point]

    fun add(
        point: Int,
        points: Points,
        x: Double,
        y: Double,
    ) {
        all[point] = Slide(points.x[point], points.y[point], x, y, clock.markNow())
    }

    /** Moves the points; returns those that have arrived, which are no longer on their way. */
    fun move(
        points: Points,
        scale: Float,
    ): Set<Int> {
        val arrived = all.filterValues { it.done(scale) == 1.0 }.keys
        all.forEach { (point, slide) ->
            val done = slide.done(scale)
            // The shorter way around the world
            val way = (slide.toX - slide.fromX).let { it - round(it) }
            points.x[point] = if (point in arrived) slide.toX else slide.fromX + way * done
            points.y[point] = if (point in arrived) slide.toY else slide.fromY + (slide.toY - slide.fromY) * done
        }
        all -= arrived
        return arrived
    }
}

/** Draws frames as long as points are on their way, and has them drawn in the picture when they have arrived. */
internal suspend fun MapState.slidePoints() {
    slideScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    snapshotFlow { version }.collect {
        while (!scene.slides.isEmpty) {
            withFrameNanos { }
            scene.slide(slideScale)
            slideFrames++
        }
        version = scene.version
    }
}
