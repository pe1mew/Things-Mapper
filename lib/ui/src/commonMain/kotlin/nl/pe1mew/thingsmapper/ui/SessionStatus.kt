// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.session_mapping
import nl.pe1mew.thingsmapper.ui.resources.session_starting
import nl.pe1mew.thingsmapper.ui.resources.session_stopping
import nl.pe1mew.thingsmapper.ui.resources.status_node
import nl.pe1mew.thingsmapper.ui.resources.status_one_packet
import nl.pe1mew.thingsmapper.ui.resources.status_packets
import nl.pe1mew.thingsmapper.ui.resources.status_position
import nl.pe1mew.thingsmapper.ui.resources.status_position_poor
import nl.pe1mew.thingsmapper.ui.resources.status_position_stale
import nl.pe1mew.thingsmapper.ui.resources.status_searching

/** The session in two lines, for the notification of a phone (FDS-2.3). */
public data class SessionStatus(
    /** Such as "Mapping · 42 packets". */
    val title: String,
    /** Such as "connected · position good". */
    val text: String,
    val lastPacket: EpochNanos?,
    /** The app uses its own position in it. */
    val usesPosition: Boolean,
    val canStop: Boolean,
)

/**
 * Null without a session. It holds only what changes now and then, no metres and no ages: every change is a new
 * notification (REQ-F-014).
 */
@OptIn(ExperimentalCoroutinesApi::class)
public fun Mapper.sessionStatus(): Flow<SessionStatus?> =
    sessions.state
        .map { it.takeIf { state -> state.isRunning }?.session?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(null)
            } else {
                val packets =
                    stores.session.sessions
                        .summary(id)
                        .map { it?.measurements ?: 0 }
                combine(sessions.state, packets, last, link(), positionWord()) { state, count, last, link, position ->
                    val word = state.word() ?: return@combine null
                    val arrived = last?.measurement?.takeIf { it.sessionId == id }?.receivedAt
                    val title = listOfNotNull(word, packets(count.toInt()).takeIf { count > 0 })
                    val canStop = state !is SessionState.Stopping
                    // The first one is there before the first packet, and never without the word
                    Draft(joined(title), joined(listOf(link, position.first)), arrived, position.second, canStop)
                }
            }
        }.distinctUntilChanged()
        .map { it?.run { SessionStatus(title.load(), text.load(), lastPacket, usesPosition, canStop) } }

private data class Draft(
    val title: Phrase,
    val text: Phrase,
    val lastPacket: EpochNanos?,
    val usesPosition: Boolean,
    val canStop: Boolean,
)

private val SessionState.isRunning get() = word() != null

private fun SessionState.word(): Phrase? =
    when (this) {
        is SessionState.Idle, is SessionState.Error -> null
        is SessionState.Starting -> phrase(Res.string.session_starting)
        is SessionState.Running -> phrase(Res.string.session_mapping)
        is SessionState.Stopping -> phrase(Res.string.session_stopping)
    }

private fun packets(count: Int) =
    if (count == 1) phrase(Res.string.status_one_packet) else phrase(Res.string.status_packets, phrase(count))

private fun Mapper.link(): Flow<Phrase> =
    combine(activeProfile, sessions.links) { profile, links -> linkIndicator(profile, links.values).state }
        .distinctUntilChanged()

/** And whether the app uses its own position. */
private fun Mapper.positionWord(): Flow<Pair<Phrase, Boolean>> =
    combine(activeProfile, position.state) { profile, state ->
        val isUsed = profile.usesOwnPosition()
        (if (isUsed) state.word(settings.accuracyWarning()) else phrase(Res.string.status_node)) to isUsed
    }.distinctUntilChanged()

private fun Profile?.usesOwnPosition() = this?.usesAppPosition ?: true

private fun PositionState.word(poorAboveM: Double): Phrase =
    when (this) {
        is PositionState.Searching -> {
            phrase(Res.string.status_searching)
        }

        is PositionState.Stale -> {
            phrase(Res.string.status_position_stale)
        }

        // Without a fix there is no age to count
        is PositionState.NoSource -> {
            positionIndicator(this, EpochNanos(0)).state
        }

        is PositionState.Current -> {
            val accuracy = fix.accuracyM
            when {
                fix.source == PositionLabel.MANUAL -> positionIndicator(this, fix.time).state
                accuracy == null || accuracy > poorAboveM -> phrase(Res.string.status_position_poor)
                else -> phrase(Res.string.status_position)
            }
        }
    }
