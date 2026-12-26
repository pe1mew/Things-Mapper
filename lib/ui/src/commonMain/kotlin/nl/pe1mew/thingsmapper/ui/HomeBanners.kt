// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.SessionError
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.ended_internal
import nl.pe1mew.thingsmapper.ui.resources.ended_key_refused
import nl.pe1mew.thingsmapper.ui.resources.ended_no_answer
import nl.pe1mew.thingsmapper.ui.resources.ended_not_encrypted
import nl.pe1mew.thingsmapper.ui.resources.ended_permission
import nl.pe1mew.thingsmapper.ui.resources.ended_storage
import nl.pe1mew.thingsmapper.ui.resources.ended_topic_refused
import nl.pe1mew.thingsmapper.ui.resources.file_problems
import nl.pe1mew.thingsmapper.ui.resources.interrupted
import nl.pe1mew.thingsmapper.ui.resources.interrupted_waiting
import nl.pe1mew.thingsmapper.ui.resources.missing_module
import nl.pe1mew.thingsmapper.ui.resources.missing_node
import nl.pe1mew.thingsmapper.ui.resources.missing_position_source
import nl.pe1mew.thingsmapper.ui.resources.missing_profile
import nl.pe1mew.thingsmapper.ui.resources.missing_secret
import nl.pe1mew.thingsmapper.ui.resources.no_notifications
import nl.pe1mew.thingsmapper.ui.resources.no_notifications_text
import nl.pe1mew.thingsmapper.ui.resources.plain_secrets
import nl.pe1mew.thingsmapper.ui.resources.plain_secrets_text
import nl.pe1mew.thingsmapper.ui.resources.points_hidden
import nl.pe1mew.thingsmapper.ui.resources.sends_failing
import nl.pe1mew.thingsmapper.ui.resources.sends_failing_text
import nl.pe1mew.thingsmapper.ui.resources.show_points
import kotlin.time.Instant

/** Why the session ended by itself (04 GUI design, SCR-13); null as long as it did not. */
internal fun endedBanner(
    state: SessionState,
    remedies: Remedies,
): Banner? {
    val error = (state as? SessionState.Error)?.error ?: return null
    val title =
        when (error) {
            is SessionError.Link -> error.error.phrase()
            SessionError.PermissionWithdrawn -> phrase(Res.string.ended_permission)
            is SessionError.Storage -> phrase(Res.string.ended_storage)
            is SessionError.Internal -> phrase(Res.string.ended_internal)
        }
    val detail =
        when (error) {
            is SessionError.Storage -> error.message
            is SessionError.Internal -> error.message
            else -> null
        }
    val buttons =
        when (error) {
            is SessionError.Link -> remedies.editProfile
            SessionError.PermissionWithdrawn -> remedies.position(isRefused = true)
            else -> emptyList()
        }
    return Banner(BannerKey(BannerKind.SESSION_ENDED), title, detail?.let(Phrase::Verbatim), buttons)
}

private fun LinkError.Terminal.phrase() =
    phrase(
        when (this) {
            LinkError.NotAuthorised -> Res.string.ended_key_refused
            LinkError.SubscriptionRefused -> Res.string.ended_topic_refused
            LinkError.PlaintextNotAcknowledged -> Res.string.ended_not_encrypted
            LinkError.NoAnswer -> Res.string.ended_no_answer
        },
    )

/** Of the last of the interrupted sessions (FDS-2.5). */
internal fun interruptedBanner(
    recovery: Recovery,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): Banner? =
    recovery.sessions.maxByOrNull { it.endedAt }?.let {
        val waiting = recovery.sessions.sumOf { session -> session.waiting }.toInt()
        Banner(
            BannerKey(BannerKind.INTERRUPTED),
            phrase(Res.string.interrupted, clockTime(it.endedAt, zone)),
            if (waiting > 0) phrase(Res.string.interrupted_waiting, phrase(waiting)) else null,
        )
    }

/** A map without points could look broken, and the choice survives a restart (04 GUI design, SCR-02). */
internal fun hiddenPointsBanner() =
    Banner(
        BannerKey(BannerKind.POINTS_HIDDEN),
        phrase(Res.string.points_hidden),
        buttons = listOf(BannerButton(phrase(Res.string.show_points), HomeEvent.ShowPoints)),
    )

internal fun noNotificationsBanner() =
    Banner(
        BannerKey(BannerKind.NO_NOTIFICATIONS),
        phrase(Res.string.no_notifications),
        phrase(Res.string.no_notifications_text),
    )

internal fun StartNotice.banner(): Banner =
    when (this) {
        is StartNotice.FileProblems -> {
            Banner(
                BannerKey(BannerKind.SETTINGS_FILE),
                phrase(Res.string.file_problems),
                Phrase.Verbatim(problems.joinToString("\n")),
            )
        }

        StartNotice.PlainSecrets -> {
            Banner(
                BannerKey(BannerKind.PLAIN_SECRETS),
                phrase(Res.string.plain_secrets),
                phrase(Res.string.plain_secrets_text),
            )
        }

        StartNotice.SendsFailing -> {
            Banner(
                BannerKey(BannerKind.SENDS_FAILING),
                phrase(Res.string.sends_failing),
                phrase(Res.string.sends_failing_text),
            )
        }
    }

/** The step that the user has to do first (FDS-2.1). */
internal fun StartProblem.phrase(): Phrase =
    phrase(
        when (this) {
            StartProblem.NO_PROFILE -> Res.string.missing_profile
            StartProblem.NO_NODE -> Res.string.missing_node
            StartProblem.NOT_IN_BUILD -> Res.string.missing_module
            StartProblem.NO_SECRET -> Res.string.missing_secret
            StartProblem.NO_POSITION_SOURCE -> Res.string.missing_position_source
        },
    )

/** Such as "14:32". */
internal fun clockTime(
    at: EpochNanos,
    zone: TimeZone,
): Phrase {
    val time = Instant.fromEpochSeconds(0, at.value).toLocalDateTime(zone).time
    return Phrase.Verbatim(listOf(time.hour, time.minute).joinToString(":") { "$it".padStart(2, '0') })
}
