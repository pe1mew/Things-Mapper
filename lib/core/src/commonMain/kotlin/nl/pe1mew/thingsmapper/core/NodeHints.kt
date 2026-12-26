// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the app has to say of the position of one [device], once in a session (FDS-4.6). */
public sealed interface NodeHint {
    public val device: String

    /** Its messages turned out to hold its own position, and from now on its points appear there. */
    public data class SendsPosition(
        override val device: String,
        val profile: ProfileId,
    ) : NodeHint

    /** It should send its own position, and several messages in a row had none. */
    public data class NoPosition(
        override val device: String,
        val reason: NoPositionReason,
    ) : NodeHint
}

/** Watches what the nodes with GPS send. The hints stay until the next session. */
public class NodeHints internal constructor(
    sessions: SessionController,
    private val profiles: ProfileStore,
    scope: CoroutineScope,
) {
    private val mutableHints = MutableStateFlow(emptyList<NodeHint>())
    public val hints: StateFlow<List<NodeHint>> = mutableHints.asStateFlow()

    /** How many messages in a row had no position. */
    private val without = mutableMapOf<String, Int>()
    private var session: SessionId? = null

    init {
        val starts = sessions.state.mapNotNull { it.running }.distinctUntilChanged()
        // One after the other, so that nothing has to be guarded
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            merge(starts.map { { begin(it) } }, sessions.events.map { { take(it) } }).collect { it() }
        }
    }

    /** *Undo*: the node takes the position of the app again, and the app never changes that by itself. */
    public suspend fun undo(hint: NodeHint.SendsPosition) {
        profiles.update(hint.profile) {
            it.withMode(hint.device, NodeMode(PositionMode.APP, setByUser = true))
        }
        mutableHints.update { it - hint }
    }

    private fun begin(new: SessionId) {
        if (new == session) return
        session = new
        without.clear()
        mutableHints.value = emptyList()
    }

    private fun take(event: SessionEvent) {
        when (event) {
            is SessionEvent.Stored -> {
                begin(event.measurement.sessionId)
                event.measurement.device
                    .name()
                    ?.let { take(it, event.measurement) }
            }

            is SessionEvent.SendsPosition -> {
                begin(event.session)
                add(NodeHint.SendsPosition(event.device, event.profile))
            }

            is SessionEvent.Changed, is SessionEvent.Moved -> {}
        }
    }

    private fun take(
        device: String,
        measurement: Measurement,
    ) {
        val reason = measurement.noPositionReason
        if (reason == null) {
            // From now on only for a node that has not had its hint yet
            if ((without[device] ?: 0) < IN_A_ROW) without.remove(device)
            mutableHints.update { hints -> hints.filterNot { it is NodeHint.NoPosition && it.device == device } }
            return
        }
        val count = (without[device] ?: 0) + 1
        without[device] = count
        if (count == IN_A_ROW) add(NodeHint.NoPosition(device, reason))
    }

    private fun add(hint: NodeHint) = mutableHints.update { it + hint }

    private companion object {
        const val IN_A_ROW = 3
    }
}
