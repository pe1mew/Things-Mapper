// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.ended_title
import nl.pe1mew.thingsmapper.ui.resources.not_sent_computer
import nl.pe1mew.thingsmapper.ui.resources.not_sent_phone
import nl.pe1mew.thingsmapper.ui.resources.packet_gateways
import nl.pe1mew.thingsmapper.ui.resources.upload_again
import nl.pe1mew.thingsmapper.ui.resources.without_position
import org.jetbrains.compose.resources.stringResource

/** What the last *Stop* left, until the user closes it or starts again (FDS-2.1). */
@Immutable
internal data class EndedSession(
    val summary: SessionSummary,
    /** The number behind *Upload again* (FDS-10.2). */
    val again: Int = 0,
)

/** Null while there is nothing to tell. The user has [closed] the one of that session. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Mapper.endedSession(closed: Flow<SessionId?>): Flow<EndedSession?> =
    combine(sessions.state.map { (it as? SessionState.Idle)?.ended?.session }, closed) { ended, closed ->
        ended.takeIf { it != closed }
    }.distinctUntilChanged().flatMapLatest { id -> if (id == null) flowOf(null) else endedSession(id) }

/** The number changes with the uploads and with their switches. */
private fun Mapper.endedSession(id: SessionId): Flow<EndedSession?> =
    combine(
        stores.session.sessions.summary(id),
        profiles.all,
        settings.observe(UploadSettings.consent),
        settings.observe(UploadSettings.customEnabled),
    ) { summary, _, _, _ -> summary?.let { EndedSession(it, choices.againCount(it)) } }

/** In the place of the banners after *Stop* (04 GUI design, SCR-02). When room is short the words scroll. */
@Composable
internal fun EndedCard(
    ended: EndedSession,
    figures: SessionFigures,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val look = modifier.fillMaxWidth().background(colours.card, shape).border(1.dp, colours.outline, shape)
    val hasMore = ended.again > 0
    Column(look.padding(bottom = if (hasMore) 4.dp else SIDE)) {
        Row(Modifier.weight(1f, fill = false)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = SIDE, top = 14.dp),
                Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(Res.string.ended_title), style = MaterialTheme.typography.titleSmall)
                Text(ended.words(figures).text(), style = MaterialTheme.typography.bodyMedium)
            }
            IconButton({ on(HomeEvent.CloseSummary) }, Modifier.size(LocalMeasures.current.target)) {
                Icon(Symbol.CLOSE.vector, stringResource(Res.string.close), tint = colours.onSurfaceVariant)
            }
        }
        if (hasMore) Rest(ended.again, on)
    }
}

/** What was not sent, with its button always in sight. */
@Composable
private fun Rest(
    count: Int,
    on: (HomeEvent) -> Unit,
) {
    val words = @Composable { modifier: Modifier ->
        val kept = if (LocalIsPhone.current) Res.string.not_sent_phone else Res.string.not_sent_computer
        Text(stringResource(kept), modifier, style = MaterialTheme.typography.bodyMedium)
    }
    val button = @Composable {
        Button({ on(HomeEvent.UploadAgain) }, Modifier.heightIn(min = LocalMeasures.current.target)) {
            Text(phrase(Res.string.upload_again, phrase(count)).text(), style = MaterialTheme.typography.labelLarge)
        }
    }
    val place = Modifier.padding(start = SIDE, end = 8.dp)
    if (LocalDensity.current.fontScale > MOST_BESIDE) {
        Column(place) {
            words(Modifier)
            button()
        }
    } else {
        Row(place, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            button()
        }
    }
}

/** Such as "42 min · 12 km · 14 GW · 128 packets (3 without position) · 125 sent". */
private fun EndedSession.words(figures: SessionFigures): Phrase {
    val duration = summary.session.endedAt?.let { time(it - summary.session.startedAt) }
    val gateways = phrase(Res.string.packet_gateways, phrase(figures.gateways))
    return joined(listOfNotNull(duration, distance(figures.distance), gateways, packets(), summary.uploadWords()))
}

/** Such as "128 packets (3 without position)". */
private fun EndedSession.packets(): Phrase {
    val count = packets(summary.measurements)
    val without = (summary.measurements - summary.withPosition).toInt()
    return if (without == 0) count else phrase(Res.string.without_position, count, phrase(without))
}

private val SIDE = 16.dp

/** With larger letters the button takes the whole width. */
private const val MOST_BESIDE = 1.3f
