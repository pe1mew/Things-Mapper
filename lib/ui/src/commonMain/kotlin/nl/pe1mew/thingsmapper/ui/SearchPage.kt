// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.ConnectionTestState
import nl.pe1mew.thingsmapper.core.HeardNode
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.with
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.choose_node
import nl.pe1mew.thingsmapper.ui.resources.gateways_many
import nl.pe1mew.thingsmapper.ui.resources.gateways_one
import nl.pe1mew.thingsmapper.ui.resources.help_link
import nl.pe1mew.thingsmapper.ui.resources.nodes_heard
import nl.pe1mew.thingsmapper.ui.resources.nodes_heard_help
import nl.pe1mew.thingsmapper.ui.resources.step_all_nodes
import nl.pe1mew.thingsmapper.ui.resources.step_busy
import nl.pe1mew.thingsmapper.ui.resources.step_connect
import nl.pe1mew.thingsmapper.ui.resources.step_done
import nl.pe1mew.thingsmapper.ui.resources.step_failed
import nl.pe1mew.thingsmapper.ui.resources.step_find
import nl.pe1mew.thingsmapper.ui.resources.step_port
import nl.pe1mew.thingsmapper.ui.resources.step_sign_in
import nl.pe1mew.thingsmapper.ui.resources.step_subscribe
import nl.pe1mew.thingsmapper.ui.resources.step_tls
import nl.pe1mew.thingsmapper.ui.resources.step_tls_valid
import nl.pe1mew.thingsmapper.ui.resources.step_uplink
import nl.pe1mew.thingsmapper.ui.resources.step_waiting
import nl.pe1mew.thingsmapper.ui.resources.test_again
import nl.pe1mew.thingsmapper.ui.resources.test_connection
import nl.pe1mew.thingsmapper.ui.resources.test_nothing_yet
import nl.pe1mew.thingsmapper.ui.resources.uplinks_many
import nl.pe1mew.thingsmapper.ui.resources.uplinks_one
import nl.pe1mew.thingsmapper.ui.resources.use_many
import nl.pe1mew.thingsmapper.ui.resources.use_one
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** *Test connection*: how far it got, and the nodes that it hears (FDS-1.4). */
@Composable
internal fun SearchPage(
    search: NodeSearch,
    form: ProfileForm,
    room: PaddingValues,
    onBack: () -> Unit,
    onUse: () -> Unit,
) {
    WhileShown(search, search.attempt) { search.run() }
    val count = search.chosenCount
    val foot: @Composable ColumnScope.() -> Unit = {
        PageButtons {
            PageButton(stringResource(Res.string.test_again), isMain = false, onClick = search::again)
            val use =
                if (count == 0) {
                    phrase(Res.string.choose_node)
                } else {
                    counted(count, Res.string.use_one, Res.string.use_many)
                }
            PageButton(use.text(), isMain = true, isEnabled = count > 0, onClick = onUse)
        }
    }
    Page(stringResource(Res.string.test_connection), room, onBack, foot) {
        Card { Steps(search) }
        Outcome(search)
        if (search.heard.isNotEmpty()) HeardNodes(search, form)
    }
}

/** To choose from, with whose position the points of each take. */
@Composable
internal fun HeardNodes(
    search: NodeSearch,
    form: ProfileForm,
) {
    var asked by remember { mutableStateOf<HeardNode?>(null) }
    var showsHelp by remember { mutableStateOf(false) }
    Text(stringResource(Res.string.nodes_heard), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(Res.string.nodes_heard_help), style = MaterialTheme.typography.bodyMedium)
    for (node in search.heard) {
        key(node.device) { HeardCard(node, search, form.profile) { asked = node } }
    }
    Link(stringResource(Res.string.help_link)) { showsHelp = true }
    asked?.let { node ->
        val choose = { mode: PositionMode ->
            form.change { it.withMode(node.device, NodeMode(mode, setByUser = true)) }
        }
        PositionSheet(node.device, node.modeIn(form.profile), node.position, choose) { asked = null }
    }
    if (showsHelp) HelpSheet { showsHelp = false }
}

/** The one of the profile, or else what its messages tell. */
private fun HeardNode.modeIn(profile: Profile) = NodeMode.after(profile.modeOf(device), position)

@Composable
private fun Outcome(search: NodeSearch) {
    val state = search.state
    val problem = state.failure?.words() ?: state.unreadable?.words()
    val style = MaterialTheme.typography.bodyMedium
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val colours = LocalColours.current
    when {
        state.failure != null -> Text(problem?.text().orEmpty(), live, colours.error, style = style)
        problem != null -> Text(problem.text(), live, colours.warnText, style = style)
        state.nothingHeardYet -> Text(stringResource(Res.string.test_nothing_yet), live, style = style)
    }
}

@Composable
private fun HeardCard(
    node: HeardNode,
    search: NodeSearch,
    profile: Profile,
    onAsk: () -> Unit,
) = Card {
    val isChosen = search.isChosen(node)
    Row(
        Modifier.toggleable(isChosen, role = Role.Checkbox) { search.toggle(node) }.padding(start = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(isChosen, null, Modifier.padding(end = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(node.device, style = MaterialTheme.typography.titleSmall)
            val counts =
                listOf(
                    counted(node.uplinks, Res.string.uplinks_one, Res.string.uplinks_many),
                    counted(node.gateways.size, Res.string.gateways_one, Res.string.gateways_many),
                )
            val muted = LocalColours.current.onSurfaceVariant
            Text(joined(counts).text(), color = muted, style = MaterialTheme.typography.bodyMedium)
            val satellites = (node.position as? NodePosition.Found)?.satellites
            ModeLine(node.modeIn(profile), satellites, onAsk)
        }
    }
}

/** What happens between the app and the server, in order. */
internal enum class Step(
    val title: StringResource,
) {
    FIND(Res.string.step_find),
    CONNECT(Res.string.step_connect),
    TLS(Res.string.step_tls),
    SIGN_IN(Res.string.step_sign_in),
    SUBSCRIBE(Res.string.step_subscribe),
    UPLINK(Res.string.step_uplink),
    ;

    companion object {
        /** The step that is under way or that failed; null when all are done. */
        fun of(state: ConnectionTestState): Step? {
            val failure = state.failure
            return when {
                failure != null -> of(failure)
                state.link == LinkState.Subscribing -> SUBSCRIBE
                state.nodes.isNotEmpty() -> null
                state.link == LinkState.Connected -> UPLINK
                else -> FIND
            }
        }

        private fun of(failure: LinkError): Step =
            when (failure) {
                is LinkError.Transport -> of(failure.problem)
                is LinkError.Certificate, LinkError.PlaintextNotAcknowledged -> TLS
                LinkError.NotAuthorised, LinkError.NoAnswer -> SIGN_IN
                LinkError.SubscriptionRefused -> SUBSCRIBE
            }

        private fun of(problem: TransportProblem): Step =
            when (problem) {
                TransportProblem.HOST_NOT_FOUND -> FIND
                TransportProblem.UNREACHABLE, TransportProblem.TIMEOUT -> CONNECT
                TransportProblem.TLS -> TLS
                TransportProblem.SERVER_UNAVAILABLE, TransportProblem.LOST -> SIGN_IN
            }
    }
}

@Composable
private fun Steps(search: NodeSearch) =
    Column(Modifier.padding(12.dp), Arrangement.spacedBy(12.dp)) {
        val state = search.state
        val here = Step.of(state)
        val steps = Step.entries.filter { it != Step.TLS || search.profile.tls }
        for (step in steps) {
            val progress =
                when {
                    here == null || step < here -> Progress.DONE
                    step > here -> Progress.WAITING
                    state.failure != null -> Progress.FAILED
                    else -> Progress.BUSY
                }
            StepLine(step, progress, step.detail(search))
        }
    }

@Composable
private fun Step.detail(search: NodeSearch): String =
    with(search.profile) {
        when (this@detail) {
            Step.FIND -> host
            Step.CONNECT -> stringResource(Res.string.step_port, port.toString())
            Step.TLS -> stringResource(Res.string.step_tls_valid)
            Step.SIGN_IN -> search.username.orEmpty()
            Step.SUBSCRIBE -> stringResource(Res.string.step_all_nodes)
            Step.UPLINK -> ""
        }
    }

private enum class Progress(
    val word: StringResource,
    val tone: Tone,
    val icon: Symbol? = null,
) {
    WAITING(Res.string.step_waiting, Tone.NEUTRAL),
    BUSY(Res.string.step_busy, Tone.NEUTRAL),
    DONE(Res.string.step_done, Tone.OK, Symbol.TICK),
    FAILED(Res.string.step_failed, Tone.ERROR, Symbol.CLOSE),
}

@Composable
private fun StepLine(
    step: Step,
    progress: Progress,
    detail: String,
) {
    val colours = LocalColours.current
    val word = stringResource(progress.word)
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = word },
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        val colour = colours.of(progress.tone)
        val mark = Modifier.size(24.dp)
        if (progress == Progress.BUSY) {
            CircularProgressIndicator(mark.padding(2.dp), colours.primary, strokeWidth = 2.dp)
        } else {
            val look =
                if (progress.icon ==
                    null
                ) {
                    mark.border(2.dp, colour, CircleShape)
                } else {
                    mark.background(colour, CircleShape)
                }
            Box(look, Alignment.Center) {
                progress.icon?.let { Icon(it.vector, null, Modifier.size(16.dp), colours.card) }
            }
        }
        Text(stringResource(step.title), style = MaterialTheme.typography.titleSmall)
        // Only what is known: a certificate that was not seen yet is not valid
        if (progress == Progress.DONE || step == Step.FIND || step == Step.CONNECT) {
            val style = MaterialTheme.typography.bodyMedium
            val cut = TextOverflow.Ellipsis
            Text(
                detail,
                Modifier.weight(1f),
                colours.onSurfaceVariant,
                textAlign = TextAlign.End,
                style = style,
                maxLines = 1,
                overflow = cut,
            )
        }
    }
}
