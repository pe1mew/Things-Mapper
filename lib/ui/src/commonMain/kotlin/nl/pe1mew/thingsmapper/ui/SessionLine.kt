// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.session_error
import nl.pe1mew.thingsmapper.ui.resources.session_mapping
import nl.pe1mew.thingsmapper.ui.resources.session_starting
import nl.pe1mew.thingsmapper.ui.resources.session_stopping
import org.jetbrains.compose.resources.StringResource

/** What the bar says on a screen that has no *Start* and *Stop* (REQ-F-010). */
internal data class SessionLine(
    val text: Phrase,
    val tone: Tone,
)

/** Null without a session. An error stays until the user has closed it, or it would go unnoticed on this screen. */
internal fun sessionLine(
    state: SessionState,
    /** Of the indicator of the link. */
    link: Tone,
    now: EpochNanos,
): SessionLine? {
    fun line(
        word: StringResource,
        startedAt: EpochNanos,
    ) = SessionLine(joined(listOf(phrase(word), time(now - startedAt))), link)

    return when (state) {
        is SessionState.Idle -> null
        is SessionState.Starting -> line(Res.string.session_starting, state.session.startedAt)
        is SessionState.Running -> line(Res.string.session_mapping, state.session.startedAt)
        is SessionState.Stopping -> line(Res.string.session_stopping, state.session.startedAt)
        is SessionState.Error -> SessionLine(phrase(Res.string.session_error), Tone.ERROR)
    }
}
