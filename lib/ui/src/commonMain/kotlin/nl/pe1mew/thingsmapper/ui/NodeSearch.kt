// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.ConnectionTestState
import nl.pe1mew.thingsmapper.core.HeardNode
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.Profile
import kotlin.time.Duration.Companion.seconds

/** The test of the connection and the nodes that it hears (FDS-1.4). Nothing of it is kept before [use]. */
@Stable
internal class NodeSearch(
    /** With the server, for what the screen says of it. */
    val profile: Profile,
    /** The name with which it signs in. */
    val username: String?,
    /** Since the connection was made, in seconds. */
    listened: Int = 0,
    private val listen: () -> Flow<ConnectionTestState>,
) {
    var listened by mutableIntStateOf(listened)
        private set
    var state by mutableStateOf(ConnectionTestState())
        private set

    /** Also of an earlier attempt: a node may send only once in a few minutes. */
    var heard: List<HeardNode> by mutableStateOf(emptyList())
        private set

    /** Changes with every *Test again*. */
    var attempt by mutableIntStateOf(0)
        private set

    private var chosen by mutableStateOf(profile.deviceIds.map { it.lowercase() }.toSet())

    val chosenCount: Int get() = heard.count(::isChosen)

    fun isChosen(node: HeardNode): Boolean = node.device.lowercase() in chosen

    fun toggle(node: HeardNode) {
        val name = node.device.lowercase()
        chosen = if (name in chosen) chosen - name else chosen + name
    }

    fun again() {
        attempt++
    }

    /** For as long as the screen shows. */
    suspend fun run() =
        coroutineScope {
            val watch =
                launch {
                    while (true) {
                        delay(1.seconds)
                        if (state.link == LinkState.Connected) listened++
                    }
                }
            follow()
            watch.cancel()
        }

    private suspend fun follow() {
        state = ConnectionTestState()
        listen().collect { now ->
            state = now
            val names = now.nodes.map { it.device }
            heard = heard.filter { it.device !in names } + now.nodes
        }
    }

    /** The nodes of [profile] that were not heard stay in it: the test says nothing of them. */
    fun use(profile: Profile): Profile {
        val names = heard.map { it.device.lowercase() }
        val silent = profile.deviceIds.filter { it.lowercase() !in names }
        val new = heard.filter(::isChosen)
        return new.fold(profile.copy(deviceIds = silent + new.map { it.device })) { all, node ->
            NodeMode.after(all.modeOf(node.device), node.position)?.let { all.withMode(node.device, it) } ?: all
        }
    }
}
