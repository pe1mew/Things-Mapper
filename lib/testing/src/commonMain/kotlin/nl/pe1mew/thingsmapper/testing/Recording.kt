// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.long
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Rfc3339
import kotlin.io.encoding.Base64
import kotlin.time.Duration

private const val NANOS_PER_MILLI = 1_000_000L

/** One message of a network server and when it arrived. */
public class RecordedMessage(
    public val time: EpochNanos,
    public val topic: String,
    public val payload: ByteArray,
) {
    /** A line of a recording (TDS-4.6), without the line break. */
    public fun toLine(): String =
        JsonObject(
            mapOf(
                "t" to JsonPrimitive(time.value.floorDiv(NANOS_PER_MILLI)),
                "topic" to JsonPrimitive(topic),
                "payload" to JsonPrimitive(Base64.encode(payload)),
            ),
        ).toString()

    public companion object {
        /** The messages of a recording in the order of their times; a line that is none is named in the error. */
        public fun parse(lines: Sequence<String>): List<RecordedMessage> =
            lines
                .mapIndexedNotNull { index, line -> if (line.isBlank()) null else parse(line, index + 1) }
                .sortedBy { it.time }
                .toList()

        private fun parse(
            line: String,
            number: Int,
        ): RecordedMessage =
            try {
                val members = Json.parseToJsonElement(line) as JsonObject
                val (time, topic, payload) =
                    listOf(
                        "t",
                        "topic",
                        "payload",
                    ).map { members.getValue(it) as JsonPrimitive }
                require(topic.isString && payload.isString)
                val nanos = time.long.also { require(it in 0..Long.MAX_VALUE / NANOS_PER_MILLI) } * NANOS_PER_MILLI
                RecordedMessage(EpochNanos(nanos), topic.content, Base64.decode(payload.content))
            } catch (e: SerializationException) {
                throw IllegalArgumentException(problem(number), e)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException(problem(number), e)
            } catch (e: NoSuchElementException) {
                throw IllegalArgumentException(problem(number), e)
            } catch (e: ClassCastException) {
                throw IllegalArgumentException(problem(number), e)
            }

        private fun problem(number: Int) = "line $number is no message of a recording"
    }
}

/**
 * When a replay does what was recorded: what happened at [from] happens at [start], and the rest [speed] times
 * as fast. When it [isMoved], the times inside the messages and the track move along, as if it all happened now;
 * otherwise they stay as they were.
 */
public class Timeline(
    private val from: EpochNanos,
    private val start: EpochNanos,
    private val speed: Double = 1.0,
    public val isMoved: Boolean = false,
) {
    init {
        require(speed > 0 && speed.isFinite()) { "a speed of $speed" }
    }

    /** When something that was recorded at [time] happens again. */
    public fun due(time: EpochNanos): EpochNanos = start + (time - from).atSpeed()

    /** What a replayed message or sentence gives for [time]. */
    public fun shown(time: EpochNanos): EpochNanos = if (isMoved) due(time) else time

    /** The same for every time in a [payload]; other bytes stay as they are, also when they are no text. */
    public fun shown(payload: ByteArray): ByteArray {
        val text = payload.decodeToString()
        // Decoding would change what is no text
        if (!isMoved || !text.encodeToByteArray().contentEquals(payload)) return payload
        return timestamp
            .replace(text) { match -> Rfc3339.parse(match.value)?.let { Rfc3339.format(due(it)) } ?: match.value }
            .encodeToByteArray()
    }

    /** The same replay once more, [later] on the time of the recording. */
    public fun again(later: Duration): Timeline = Timeline(from, start + later.atSpeed(), speed, isMoved)

    // Not divided by 1.0: a Double has not enough digits for nanoseconds of many days
    private fun Duration.atSpeed(): Duration = if (speed == 1.0) this else this / speed

    private companion object {
        val timestamp = Regex("""\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?(Z|[+-]\d\d:\d\d)""")
    }
}

/** The [message] as it arrives in a replay. */
internal fun Timeline.replayed(
    message: RecordedMessage,
    now: EpochNanos,
): RawMessage = RawMessage(message.topic, shown(message.payload), now)
