// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** What the app knows of its own position (FDS-4.4). */
public sealed interface PositionState {
    /** [problem] is null when nobody asks for the position. */
    public data class NoSource(
        val problem: SourceProblem?,
    ) : PositionState

    public data object Searching : PositionState

    public data class Current(
        val fix: Fix,
    ) : PositionState

    /** No fix within the freshness window; [fix] is the last one. */
    public data class Stale(
        val fix: Fix,
    ) : PositionState
}

/**
 * The current fix out of those of all [sources] (FDS-4.2). The sources run while somebody collects
 * [fixes], a session or the map, and stop when the last one is gone.
 */
public class CurrentPosition(
    private val sources: List<PositionSource>,
    clock: Clock,
    scope: CoroutineScope,
    private val settings: () -> PositionSettings,
) {
    private val time = FixTime(clock)
    private val chosen =
        MutableSharedFlow<Fix>(extraBufferCapacity = WAITING, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val mutableState = MutableStateFlow<PositionState>(PositionState.NoSource(null))

    public val fixes: SharedFlow<Fix> = chosen.asSharedFlow()
    public val state: StateFlow<PositionState> = mutableState.asStateFlow()

    init {
        scope.launch {
            chosen.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { if (it && sources.isNotEmpty()) run() }
        }
    }

    /** Now, on the time scale of the fixes. */
    internal fun now(): EpochNanos = time.now()

    private suspend fun run() {
        val arrived = Channel<Fix>(Channel.UNLIMITED)
        val fromFixes = MutableStateFlow<PositionState>(PositionState.Searching)
        try {
            coroutineScope {
                sources.forEach { source ->
                    // Listens before the source starts, or the first fix might be missed
                    launch(start = CoroutineStart.UNDISPATCHED) { source.fixes.collect { arrived.send(it) } }
                }
                launch { choose(arrived, fromFixes) }
                sources.forEach { it.start() }
                launch {
                    combine(sources.map { it.status }) { it.problem() }
                        .combine(fromFixes) { problem, state -> problem?.let(PositionState::NoSource) ?: state }
                        .collect { mutableState.value = it }
                }
                awaitCancellation()
            }
        } finally {
            withContext(NonCancellable) { sources.forEach { it.stop() } }
            mutableState.value = PositionState.NoSource(null)
        }
    }

    private suspend fun choose(
        arrived: Channel<Fix>,
        state: MutableStateFlow<PositionState>,
    ) {
        val recent = mutableListOf<Fix>()
        var last: Fix? = null
        arrived.consumeAsFlow().collectLatest { fix ->
            time.seen(fix)
            recent += fix
            // Again when the current fix expires: a coarser one may have waited for that (FDS-4.2)
            while (true) {
                val now = time.now()
                val window = settings().freshnessWindow
                recent.removeAll { !Freshness.isFresh(it, now, window) }
                val current = FixSelector.choose(recent, now, window)
                if (current == null) {
                    last?.let { state.value = PositionState.Stale(it) }
                    break
                }
                if (current != last) {
                    last = current
                    state.value = PositionState.Current(current)
                    chosen.tryEmit(current)
                }
                delay(window - (now - current.time) + 1.milliseconds)
            }
        }
    }

    private companion object {
        /** More than a session needs, whose track takes a fix at once. */
        const val WAITING = 64
    }
}

/** Null as long as one source works. */
private fun Array<SourceStatus>.problem(): SourceProblem? =
    map { (it as? SourceStatus.Unavailable)?.problem }.takeIf { null !in it }?.first()
