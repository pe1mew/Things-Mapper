// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/** A node of the application, to choose from. */
public data class HeardNode(
    /** As the profile names it: a device id of The Things Stack, an EUI of ChirpStack. */
    val device: String,
    val uplinks: Int,
    val gateways: Set<String>,
    /** Whether its last uplink held a position of its own (FDS §3.2.3). */
    val position: NodePosition,
)

/** How far a test of a profile is (FDS-1.4). */
public data class ConnectionTestState(
    val link: LinkState = LinkState.Disconnected,
    /** The first thing that failed; then the test is over. */
    val failure: LinkError? = null,
    val nodes: List<HeardNode> = emptyList(),
    /** The last message that could not be read. */
    val unreadable: ParseResult.Error? = null,
    /** Connected for a minute and no uplink; no failure, since many nodes send once in a few minutes. */
    val nothingHeardYet: Boolean = false,
)

/** Tries a profile before it is saved. It stores nothing. */
public class ConnectionTest(
    private val source: NetworkSourceModule,
    private val deps: InterfaceDeps,
) {
    /** Listens to all nodes of the application for as long as it is collected. */
    public fun run(
        profile: Profile,
        secret: Secret,
    ): Flow<ConnectionTestState> =
        channelFlow { listen(source.link(deps), profile.copy(allNodes = true), secret) }.conflate()

    private suspend fun ProducerScope<ConnectionTestState>.listen(
        link: LinkPort,
        profile: Profile,
        secret: Secret,
    ) {
        val state = MutableStateFlow(ConnectionTestState())
        launch { link.messages.collect { raw -> state.update { it.with(raw, profile) } } }
        launch { link.connect(source.config(profile), secret) }
        launch {
            var hasConnected = false
            link.state.collect { now ->
                hasConnected = hasConnected || now == LinkState.Connected
                // Once it has worked, a loss is something the link repairs by itself
                val failure =
                    when (now) {
                        is LinkState.Failed -> now.error
                        is LinkState.Backoff -> now.error.takeUnless { hasConnected }
                        else -> null
                    }
                state.update { it.copy(link = now, failure = failure) }
            }
        }
        launch {
            state.first { it.link == LinkState.Connected }
            delay(WAIT)
            state.update { it.copy(nothingHeardYet = it.nodes.isEmpty()) }
        }
        state.first {
            send(it)
            it.failure != null
        }
        coroutineContext.cancelChildren()
    }

    private fun ConnectionTestState.with(
        raw: RawMessage,
        profile: Profile,
    ): ConnectionTestState =
        when (val result = source.adapter.parse(raw, profile)) {
            is ParseResult.Error -> copy(unreadable = result)
            is ParseResult.Ignored -> this
            is ParseResult.Parsed -> with(result.uplink, source.adapter.deviceOf(raw))
        }

    private fun ConnectionTestState.with(
        uplink: ParsedUplink,
        device: String?,
    ): ConnectionTestState {
        val name = device ?: return this
        val before = nodes.find { it.device == name }
        val gateways = before?.gateways.orEmpty() + uplink.receptions.map { it.gatewayId }
        val now = HeardNode(name, (before?.uplinks ?: 0) + 1, gateways, uplink.nodePosition)
        return copy(nodes = nodes.filter { it.device != name } + now, unreadable = null, nothingHeardYet = false)
    }

    private companion object {
        val WAIT = 60.seconds
    }
}
