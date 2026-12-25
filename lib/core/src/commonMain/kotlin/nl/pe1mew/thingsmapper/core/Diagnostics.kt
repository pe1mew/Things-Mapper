// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

public enum class EventKind {
    /** The start of the app: its files, its installation id. */
    APP,
    SESSION,
    LINK,
    POSITION,
    UPLOAD,
    PARSE_ERROR,
    QUEUE,
}

public data class DiagnosticsEvent(
    val at: EpochNanos,
    val kind: EventKind,
    val message: String,
)

/** The start of a message that could not be read, without secrets (FDS-3.4). */
public data class ParseSample(
    val at: EpochNanos,
    val reason: ParseError,
    val text: String,
)

/** What is counted since the start of the session (REQ-NF-050). */
public data class Counters(
    /** All that arrived, whatever became of it. */
    val messages: Long = 0,
    /** Of nodes that the profile does not map. */
    val notMapped: Long = 0,
    val ignored: Long = 0,
    val parseErrors: Long = 0,
    /** Back to 0 with every message that can be read; from 10 on the profile has the wrong type (FDS-3.4). */
    val parseErrorsInARow: Int = 0,
    val queueDepth: Int = 0,
    val deepestQueue: Int = 0,
    val dropped: Long = 0,
    val reconnects: Long = 0,
    val delays: DeliveryDelays = DeliveryDelays(),
)

/** How long uplinks were under way, counted in steps of 0.1 s, so that a long session needs little memory. */
public class DeliveryDelays private constructor(
    private val counts: Map<Long, Long>,
) {
    public constructor() : this(emptyMap())

    public val medianMs: Long? get() = percentile(MEDIAN)
    public val percentile95Ms: Long? get() = percentile(HIGH)

    internal fun with(delayMs: Long): DeliveryDelays {
        val step = minOf(delayMs, LONGEST_MS).floorDiv(STEP_MS)
        return DeliveryDelays(counts + (step to (counts[step] ?: 0) + 1))
    }

    /** The delay that [part] of the uplinks did not exceed, rounded down to a step. */
    private fun percentile(part: Double): Long? {
        val enough = counts.values.sum() * part
        var seen = 0L
        return counts.keys
            .sorted()
            .firstOrNull { step ->
                seen += counts.getValue(step)
                seen >= enough
            }?.times(STEP_MS)
    }

    override fun equals(other: Any?): Boolean = other is DeliveryDelays && other.counts == counts

    override fun hashCode(): Int = counts.hashCode()

    override fun toString(): String = "median $medianMs ms, 95 % $percentile95Ms ms"

    private companion object {
        const val STEP_MS = 100L

        /** Everything that waited longer counts as this. */
        const val LONGEST_MS = 600_000L
        const val MEDIAN = 0.5
        const val HIGH = 0.95
    }
}

/** What happened, for the diagnostics screen and a bug report (FDS-13.1). */
public class Diagnostics(
    private val store: EventStore,
    private val clock: Clock,
    private val clean: (String) -> String = Redaction::json,
) {
    private val mutableCounters = MutableStateFlow(Counters())
    private val mutableSamples = MutableStateFlow(emptyList<ParseSample>())

    public val counters: StateFlow<Counters> = mutableCounters.asStateFlow()

    /** The last 20, oldest first; only in memory. */
    public val samples: StateFlow<List<ParseSample>> = mutableSamples.asStateFlow()

    /** Keeps an event, without its secrets. An event that cannot be stored never stops what it is about. */
    public suspend fun record(
        kind: EventKind,
        message: String,
    ) {
        @Suppress("TooGenericExceptionCaught") // Every database has exceptions of its own
        try {
            store.add(DiagnosticsEvent(clock.now(), kind, clean(message)))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The next write of the session meets the same fault and ends it
        }
    }

    internal fun reset() {
        mutableCounters.value = Counters()
    }

    internal fun count(change: Counters.() -> Counters) {
        mutableCounters.update(change)
    }

    internal suspend fun parseError(
        error: ParseResult.Error,
        at: EpochNanos,
    ) {
        count { copy(parseErrors = parseErrors + 1, parseErrorsInARow = parseErrorsInARow + 1) }
        mutableSamples.update { (it + ParseSample(at, error.reason, error.sample)).takeLast(SAMPLES) }
        record(EventKind.PARSE_ERROR, error.reason.name)
    }

    private companion object {
        const val SAMPLES = 20
    }
}
