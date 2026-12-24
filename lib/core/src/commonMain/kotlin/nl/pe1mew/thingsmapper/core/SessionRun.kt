// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** Why a session ends; the first reason counts. */
internal sealed interface Ending {
    data object Stop : Ending

    /** The system closes the app (FDS-2.5). */
    data object Interrupted : Ending

    data class Failed(
        val error: SessionError,
    ) : Ending
}

/** The parts of a running session: its links, its pipeline and its track. */
internal class SessionRun(
    bindings: List<Binding>,
    private val pipeline: MeasurementPipeline,
    private val track: TrackStore,
    private val services: SessionServices,
    private val links: MutableStateFlow<Map<BindingId, LinkState>>,
    private val ending: CompletableDeferred<Ending>,
) {
    private val active = bindings.map(::ActiveBinding)
    private val receivers = mutableMapOf<BindingId, Job>()
    private val diagnostics = services.diagnostics

    /** Completes when the session can do something useful: a link is up or there is a position. */
    val isUseful = CompletableDeferred<Unit>()
    private lateinit var worker: Job
    private lateinit var saver: Job

    fun open(scope: CoroutineScope) {
        worker = scope.launch { pipeline.run() }
        saver = scope.launch { track.save() }
        scope.launch { followProfiles() }
        scope.launch {
            combine(active.map { it.usesAppPosition }) { uses -> uses.any { it } }
                .distinctUntilChanged()
                .collectLatest { if (it) followPosition() }
        }
        active.forEach { from ->
            // Listens before the link connects, or the first message might be missed
            receivers[from.id] =
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    from.binding.link.messages
                        .collect { pipeline.submit(from, it) }
                }
            scope.launch { followLink(from) }
            scope.launch { from.binding.run { link.connect(config, secret) } }
        }
    }

    /** Steps 1 to 4 of *Stop* (FDS-2.1); returns how many measurements are not sent. */
    suspend fun close(reason: Ending): Int =
        coroutineScope {
            val stopped = services.clock.monotonicNanos()
            val received =
                launch {
                    active.filter { it.isRunning.value }.map { launch { disconnect(it) } }.joinAll()
                    val passed = (services.clock.monotonicNanos() - stopped).nanoseconds
                    pipeline.finish(worker, PROCESSING - passed)
                    track.close()
                    saver.join()
                }
            // Beside it, so that a request has as much time as there is
            when (reason) {
                is Ending.Failed -> {
                    received.join()
                    0
                }

                Ending.Interrupted -> {
                    services.uploads.pause(REQUESTS) { received.join() }
                    0
                }

                Ending.Stop -> {
                    services.uploads.pause(REQUESTS) {
                        received.join()
                        storing { services.stores.outbox.discard(DiscardScope.Everything) }
                    }
                }
            }
        }

    /** Stops one binding; returns false when no other one runs. */
    suspend fun close(binding: BindingId): Boolean {
        active.find { it.id == binding && it.isRunning.value }?.let {
            it.isRunning.value = false
            disconnect(it)
        }
        return active.any { it.isRunning.value }
    }

    private suspend fun disconnect(from: ActiveBinding) {
        withTimeoutOrNull(DISCONNECTING) {
            from.binding.link.disconnect()
            receivers.getValue(from.id).join()
        }
        receivers.getValue(from.id).cancel()
    }

    private suspend fun followProfiles() {
        services.stores.profiles.profiles().collect { profiles ->
            active.forEach { from ->
                profiles.find { it.id == from.binding.profile.id }?.let {
                    from.profile.value = it
                    from.binding.run { link.changeTopics(adapter.topics(it)) }
                }
            }
        }
    }

    private suspend fun followLink(from: ActiveBinding) {
        var wasConnected = false
        from.binding.link.state.collect { state ->
            links.update { it + (from.id to state) }
            if (state != LinkState.Disconnected) diagnostics.record(EventKind.LINK, state.text())
            if (state == LinkState.Connected) {
                if (wasConnected) diagnostics.count { copy(reconnects = reconnects + 1) }
                wasConnected = true
                isUseful.complete(Unit)
            }
            if (state is LinkState.Failed) ending.complete(Ending.Failed(SessionError.Link(from.id, state.error)))
        }
    }

    /** Fills the track, for as long as a node needs the position of the app (FDS-4.6). */
    private suspend fun followPosition() {
        coroutineScope {
            launch { followSource() }
            services.position.fixes.collect {
                track.add(it)
                isUseful.complete(Unit)
            }
        }
    }

    private suspend fun followSource() {
        var hasWorked = false
        services.position.state.distinctUntilChangedBy { it.text() }.collect { state ->
            diagnostics.record(EventKind.POSITION, state.text())
            when {
                state !is PositionState.NoSource -> {
                    hasWorked = true
                }

                // Refused from the start is no reason to stop: the indicator says what is missing
                hasWorked && state.problem == SourceProblem.NO_PERMISSION -> {
                    ending.complete(Ending.Failed(SessionError.PermissionWithdrawn))
                }
            }
        }
    }

    private companion object {
        /** Together with the last writes these stay within the 10 s of FDS-2.1. */
        val DISCONNECTING = 2.seconds
        val PROCESSING = 5.seconds
        val REQUESTS = 9.seconds
    }
}

private fun PositionState.text() =
    when (this) {
        is PositionState.NoSource -> "No source: ${problem ?: "stopped"}"
        PositionState.Searching -> "Searching"
        is PositionState.Current -> "Fix from ${fix.source.label}"
        is PositionState.Stale -> "Fix expired"
    }

private fun LinkState.text() =
    when (this) {
        LinkState.Disconnected -> "Disconnected"
        LinkState.Connecting -> "Connecting"
        LinkState.Subscribing -> "Subscribing"
        LinkState.Connected -> "Connected"
        is LinkState.Backoff -> "Tries again: $error"
        is LinkState.Failed -> "Failed: $error"
    }
