// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.channels.Channel
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The track of a running session: the last 10 minutes in memory, all of it in [store] (FDS-4.5). [onAdded] hears of
 * every fix that is part of it.
 */
internal class TrackStore(
    private val session: SessionId,
    private val store: FixStore,
    private val onAdded: (Fix) -> Unit = {},
) {
    /** The fixes near a time; [isPast] when later ones exist already, so that nothing has to be waited for. */
    class Section(
        val fixes: List<Fix>,
        val isPast: Boolean,
    )

    private val unsaved = Channel<Fix>(Channel.UNLIMITED)
    private var due: EpochNanos? = null

    @Volatile
    private var isShortened = false

    @Volatile
    var recent: List<Fix> = emptyList()
        private set

    /** Tells the pipeline that a fix has come. */
    val added = Channel<Unit>(Channel.CONFLATED)

    /** Takes a fix in at once, at most one in a second; [save] stores it. Called by one coroutine only. */
    fun add(fix: Fix) {
        if (fix.isTooCoarse()) return
        var track = recent
        if (track.isNotEmpty() && fix.time <= track.last().time) {
            // The choice fell on an earlier one after all, or the time was set back: go on from there
            track = track.takeWhile { it.time < fix.time }
            due = null
        }
        if (due?.let { fix.time < it } == true) return
        val early = fix.time + -EARLY
        due = maxOf(due ?: early, early) + STEP
        val kept = track.dropWhile { it.time < fix.time + -MEMORY }
        if (kept.size < track.size) isShortened = true
        recent = kept + fix
        unsaved.trySend(fix)
        added.trySend(Unit)
        onAdded(fix)
    }

    suspend fun around(
        time: EpochNanos?,
        window: Duration,
    ): Section {
        val memory = recent
        val isInMemory = time == null || !isShortened || memory.first().time <= time + -window
        return if (isInMemory) {
            Section(memory, isPast = false)
        } else {
            Section(storing { store.between(session, time + -window, time + window) }, isPast = true)
        }
    }

    /** Stores the track until [close], beside the pipeline, which must not wait for it. */
    suspend fun save() {
        for (fix in unsaved) storing { store.append(session, fix) }
    }

    fun close() {
        unsaved.close()
    }

    private companion object {
        val MEMORY = 10.minutes
        val STEP = 1.seconds

        /** A receiver that sends every second is not exact; without this every other fix might be left out. */
        val EARLY = 200.milliseconds
    }
}

private const val COARSE_M = 50.0

/** From the mobile network only: good enough to show, never to place a measurement (FDS-4.1). */
private fun Fix.isTooCoarse() = source == PositionLabel.NETWORK && (accuracyM ?: Double.MAX_VALUE) > COARSE_M
