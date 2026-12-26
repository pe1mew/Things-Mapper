// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.text
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.application_of
import nl.pe1mew.thingsmapper.ui.resources.connected_encrypted
import nl.pe1mew.thingsmapper.ui.resources.connected_plain
import nl.pe1mew.thingsmapper.ui.resources.connecting_to
import nl.pe1mew.thingsmapper.ui.resources.enter_node
import nl.pe1mew.thingsmapper.ui.resources.key_of
import nl.pe1mew.thingsmapper.ui.resources.listen_text
import nl.pe1mew.thingsmapper.ui.resources.listen_title
import nl.pe1mew.thingsmapper.ui.resources.listening
import nl.pe1mew.thingsmapper.ui.resources.node_later
import nl.pe1mew.thingsmapper.ui.resources.not_here
import nl.pe1mew.thingsmapper.ui.resources.quiet_check
import nl.pe1mew.thingsmapper.ui.resources.quiet_console_chirpstack
import nl.pe1mew.thingsmapper.ui.resources.quiet_console_tts
import nl.pe1mew.thingsmapper.ui.resources.quiet_on
import nl.pe1mew.thingsmapper.ui.resources.quiet_registered
import nl.pe1mew.thingsmapper.ui.resources.quiet_text
import nl.pe1mew.thingsmapper.ui.resources.quiet_title
import nl.pe1mew.thingsmapper.ui.resources.still_listening
import nl.pe1mew.thingsmapper.ui.resources.try_again
import nl.pe1mew.thingsmapper.ui.resources.use_many
import nl.pe1mew.thingsmapper.ui.resources.use_one
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** *Now let your node send*: what works, and every node that is heard (FDS-1.4, FDS-12.1). */
@Composable
internal fun ListenPage(
    connecting: Connecting,
    parts: OnboardingParts,
) {
    connecting.search?.let { ListenPage(it, connecting.form, parts) }
}

@Composable
internal fun ListenPage(
    search: NodeSearch,
    form: ProfileForm,
    parts: OnboardingParts,
) {
    val isQuiet = search.state.nothingHeardYet && search.heard.isEmpty() && search.state.failure == null
    val title = stringResource(if (isQuiet) Res.string.quiet_title else Res.string.listen_title)
    var isAdding by remember { mutableStateOf(false) }
    val foot: @Composable ColumnScope.() -> Unit = {
        val count = search.chosenCount
        if (count > 0) {
            val use = counted(count, Res.string.use_one, Res.string.use_many).text()
            PageButtons { PageButton(use, isMain = true) { parts.on(OnboardingEvent.UseNodes) } }
        } else {
            // The nodes that are heard may all be of somebody else
            PageButtons { PageButton(stringResource(Res.string.enter_node), isMain = false) { isAdding = true } }
            PageButtons { PageButton(stringResource(Res.string.node_later), isMain = true, onClick = parts.next) }
        }
    }
    StepPage(OnboardingStep.LISTEN, title, parts.back, foot) {
        Card { Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) { Works(search, form.profile) } }
        val failure = search.state.failure
        when {
            failure != null -> Failed(failure, search::again)
            isQuiet -> Quiet(form.profile)
            else -> Text(stringResource(Res.string.listen_text))
        }
        if (failure == null && search.state.link == LinkState.Connected) Listening(search.listened.seconds, isQuiet)
        search.state.unreadable?.let { Note(it.words().text(), isWarning = true) }
        if (search.heard.isNotEmpty()) {
            HeardNodes(search, form)
            if (search.chosenCount ==
                0
            ) {
                Text(stringResource(Res.string.not_here), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (isAdding) {
        AddNode(form, { isAdding = false }) { parts.on(OnboardingEvent.UseNodes) }
    }
}

/** What works so far, with a mark. */
@Composable
private fun Works(
    search: NodeSearch,
    profile: Profile,
) {
    if (ProfileField.TENANT_ID.isUsed(profile)) {
        Ticked(phrase(Res.string.key_of, Phrase.Verbatim(profile.applicationId.orEmpty())))
    } else {
        Ticked(phrase(Res.string.application_of, Phrase.Verbatim(profile.applicationId.orEmpty())))
    }
    if (search.state.link == LinkState.Connected && search.state.failure == null) {
        val server = Phrase.Verbatim(profile.host)
        Ticked(phrase(if (profile.tls) Res.string.connected_encrypted else Res.string.connected_plain, server))
    } else if (search.state.failure == null) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), LocalColours.current.primary, strokeWidth = 2.dp)
            Text(phrase(Res.string.connecting_to, Phrase.Verbatim(profile.host)).text())
        }
    }
}

@Composable
private fun Ticked(words: Phrase) =
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        val colours = LocalColours.current
        Box(Modifier.size(20.dp).background(colours.ok, CircleShape), Alignment.Center) {
            Icon(Symbol.TICK.vector, null, Modifier.size(14.dp), colours.card)
        }
        Text(words.text(), style = MaterialTheme.typography.titleSmall)
    }

@Composable
private fun Failed(
    failure: LinkError,
    onAgain: () -> Unit,
) {
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text(failure.words().text(), live, LocalColours.current.error)
    Link(stringResource(Res.string.try_again), onClick = onAgain)
}

/** No failure: a node may send only once in a few minutes. */
@Composable
private fun Quiet(profile: Profile) {
    Text(stringResource(Res.string.quiet_text))
    Text(stringResource(Res.string.quiet_check), style = MaterialTheme.typography.titleMedium)
    Points(
        phrase(Res.string.quiet_on),
        phrase(Res.string.quiet_registered, Phrase.Verbatim(profile.applicationId.orEmpty())),
    )
    if (ProfileField.TENANT_ID.isUsed(profile)) {
        Points(phrase(Res.string.quiet_console_tts))
    } else {
        Points(phrase(Res.string.quiet_console_chirpstack))
    }
}

/** How long, as on a watch. */
@Composable
private fun Listening(
    duration: Duration,
    isLong: Boolean,
) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    val colours = LocalColours.current
    Icon(Symbol.LISTEN.vector, null, tint = colours.primary)
    val words = if (isLong) Res.string.still_listening else Res.string.listening
    val style = MaterialTheme.typography.titleSmall
    Text(phrase(words, Phrase.Verbatim(duration.onWatch())).text(), color = colours.primary, style = style)
}

/** Such as "0:23". */
private fun Duration.onWatch() =
    toComponents { minutes, seconds, _ ->
        val twoDigits = "$seconds".padStart(2, '0') // no text
        "$minutes:$twoDigits"
    }

private fun ProfileField.isUsed(profile: Profile) = profile.text(this).isNotEmpty()
