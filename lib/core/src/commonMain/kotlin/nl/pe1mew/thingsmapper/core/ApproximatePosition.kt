// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/** Shows about where the user is, and never places a measurement (FDS-4.1). */
public val Fix.isApproximate: Boolean get() = source == PositionLabel.NETWORK

/**
 * About where the user is while the chosen receiver still searches, for the map only: it never comes near a session
 * (FDS-4.1). Null while the receiver has a position, or the user does not want it. Somebody has to collect it, and
 * nothing is asked of the phone before the receiver had some time for itself, because others hear of that question.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun approximatePosition(
    settings: SettingsStore,
    receivers: List<PositionSourceModule>,
    position: Flow<PositionState>,
    deps: InterfaceDeps,
): Flow<Fix?> =
    combine(
        settings.observe(ReceiverSettings.approximate),
        settings.observe(ReceiverSettings.source),
        position,
    ) { isWanted, chosen, state -> chosen.takeIf { isWanted && state is PositionState.Searching } }
        .distinctUntilChanged()
        .flatMapLatest { chosen -> fixesOf(receivers.find { it.id.value == chosen }?.approximate, deps) }

private fun fixesOf(
    make: ((InterfaceDeps) -> PositionSource)?,
    deps: InterfaceDeps,
): Flow<Fix?> =
    channelFlow {
        send(null)
        if (make == null) return@channelFlow
        delay(ALONE)
        val source = make(deps)
        try {
            // Listens before the source starts, or the first fix might be missed
            launch(start = CoroutineStart.UNDISPATCHED) { source.fixes.collect { send(it) } }
            source.start()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { source.stop() }
        }
    }

/** A receiver that has worked a moment ago needs less than this. */
private val ALONE = 5.seconds
