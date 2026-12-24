// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import kotlinx.coroutines.delay
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.testing.RecordedMessage
import nl.pe1mew.thingsmapper.testing.Timeline
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

private const val NANOS_PER_SECOND = 1_000_000_000L

object SystemClock : Clock {
    override fun now(): EpochNanos = Instant.now().run { EpochNanos(epochSecond * NANOS_PER_SECOND + nano) }

    override fun monotonicNanos(): Long = System.nanoTime()
}

/** Something that was recorded at [time] and happens again. */
class Step(
    val time: EpochNanos,
    val run: suspend (Timeline) -> Unit,
)

data class Pace(
    val speed: Double = 1.0,
    val isLoop: Boolean = false,
    /** See [Timeline.isMoved]. */
    val isMoved: Boolean = false,
)

/** Does the [steps] at the times of the recording, all on one timeline. */
suspend fun play(
    steps: List<Step>,
    pace: Pace,
    clock: Clock = SystemClock,
) {
    val sorted = steps.sortedBy { it.time }
    val from = sorted.first().time
    var timeline = Timeline(from, clock.now(), pace.speed, pace.isMoved)
    do {
        for (step in sorted) {
            delay(timeline.due(step.time) - clock.now())
            step.run(timeline)
        }
        timeline = timeline.again(sorted.last().time - from + 1.seconds)
    } while (pace.isLoop)
}

/** Another start for the topics that begin with [old], such as another application. */
class Rewrite(
    private val old: String,
    private val new: String,
) {
    fun apply(topic: String): String = if (topic.startsWith(old)) new + topic.removePrefix(old) else topic
}

fun messageSteps(
    recording: List<RecordedMessage>,
    rewrite: Rewrite?,
    publish: suspend (topic: String, payload: ByteArray) -> Unit,
): List<Step> =
    recording.map { message ->
        Step(message.time) { publish(rewrite?.apply(message.topic) ?: message.topic, it.shown(message.payload)) }
    }

fun trackSteps(
    track: List<Sentences>,
    write: (String) -> Unit,
): List<Step> =
    track.map { sentences ->
        Step(sentences.time) { timeline -> sentences.at(timeline.shown(sentences.time)).forEach(write) }
    }
