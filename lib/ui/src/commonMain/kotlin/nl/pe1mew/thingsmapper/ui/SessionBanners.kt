// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodeHint
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.SessionAlerts
import nl.pe1mew.thingsmapper.core.Since
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadActivity
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.alert_certificate
import nl.pe1mew.thingsmapper.ui.resources.alert_certificate_text
import nl.pe1mew.thingsmapper.ui.resources.alert_link
import nl.pe1mew.thingsmapper.ui.resources.alert_position
import nl.pe1mew.thingsmapper.ui.resources.alert_position_text
import nl.pe1mew.thingsmapper.ui.resources.alert_silent
import nl.pe1mew.thingsmapper.ui.resources.alert_unreadable
import nl.pe1mew.thingsmapper.ui.resources.alert_unreadable_text
import nl.pe1mew.thingsmapper.ui.resources.details
import nl.pe1mew.thingsmapper.ui.resources.edit_endpoint
import nl.pe1mew.thingsmapper.ui.resources.hint_no_fields
import nl.pe1mew.thingsmapper.ui.resources.hint_no_fix
import nl.pe1mew.thingsmapper.ui.resources.hint_not_decoded
import nl.pe1mew.thingsmapper.ui.resources.hint_sends
import nl.pe1mew.thingsmapper.ui.resources.hint_sends_text
import nl.pe1mew.thingsmapper.ui.resources.keeps_trying
import nl.pe1mew.thingsmapper.ui.resources.paused_custom
import nl.pe1mew.thingsmapper.ui.resources.paused_no_answer
import nl.pe1mew.thingsmapper.ui.resources.paused_not_found
import nl.pe1mew.thingsmapper.ui.resources.paused_public
import nl.pe1mew.thingsmapper.ui.resources.paused_refused
import nl.pe1mew.thingsmapper.ui.resources.paused_refused_custom
import nl.pe1mew.thingsmapper.ui.resources.paused_unexpected
import nl.pe1mew.thingsmapper.ui.resources.retry_now
import nl.pe1mew.thingsmapper.ui.resources.undo
import nl.pe1mew.thingsmapper.ui.resources.what_to_do
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What goes wrong in the session that runs (FDS-11); [lasting] says for how long. */
internal fun SessionAlerts.banners(
    remedies: Remedies,
    /** Not allowed, or switched off in the phone. */
    isLocationOff: Boolean,
    lasting: (Since) -> Duration,
): List<Banner> {
    val link =
        certificate?.let { certificateBanner(it, remedies) }
            // The certificate says it better
            ?: linkDown?.let {
                val name = Phrase.Verbatim(remedies.profile?.name.orEmpty())
                val title = phrase(Res.string.alert_link, name, rough(lasting(it)))
                Banner(
                    BannerKey(BannerKind.LINK_DOWN),
                    title,
                    phrase(Res.string.keeps_trying),
                    details(EventFilter.LINK),
                )
            }
    return listOfNotNull(
        link,
        Banner(
            BannerKey(BannerKind.UNREADABLE),
            phrase(Res.string.alert_unreadable),
            phrase(Res.string.alert_unreadable_text),
            remedies.editProfile,
        ).takeIf { isUnreadable },
        silent?.let {
            val title = phrase(Res.string.alert_silent, rough(lasting(it)))
            Banner(BannerKey(BannerKind.NO_PACKET), title, buttons = details(EventFilter.ALL))
        },
        noPosition?.let {
            Banner(
                BannerKey(BannerKind.NO_POSITION),
                phrase(Res.string.alert_position, rough(lasting(it))),
                phrase(Res.string.alert_position_text),
                remedies.position(isLocationOff),
            )
        },
    )
}

/** To what happened before. */
private fun details(filter: EventFilter) =
    listOf(BannerButton(phrase(Res.string.details), HomeEvent.ShowDetails(filter)))

private fun certificateBanner(
    certificate: LinkError.Certificate,
    remedies: Remedies,
) = Banner(
    BannerKey(BannerKind.CERTIFICATE),
    phrase(Res.string.alert_certificate, Phrase.Verbatim(remedies.profile?.host.orEmpty())),
    phrase(
        Res.string.alert_certificate_text,
        Phrase.Verbatim(certificate.subject),
        Phrase.Verbatim(certificate.issuer),
    ),
    remedies.editProfile,
)

/** Null while the target takes uploads (FDS-10.2). */
internal fun UploadStatus.banner(): Banner? {
    if (activity != UploadActivity.PAUSED) return null
    val isCustom = state.target == TargetId.CUSTOM
    val text =
        when (state.pauseReason) {
            PauseReason.ENDPOINT_NOT_FOUND -> Res.string.paused_not_found
            PauseReason.ACCESS_REFUSED -> if (isCustom) Res.string.paused_refused_custom else Res.string.paused_refused
            PauseReason.UNEXPECTED_ANSWER -> Res.string.paused_unexpected
            PauseReason.NO_ANSWER, null -> Res.string.paused_no_answer
        }
    val edit = BannerButton(phrase(Res.string.edit_endpoint), HomeEvent.OpenSettings(SettingsPage.MY_SERVER))
    return Banner(
        BannerKey(BannerKind.UPLOAD_PAUSED, state.target.name),
        phrase(if (isCustom) Res.string.paused_custom else Res.string.paused_public),
        phrase(text),
        listOfNotNull(
            BannerButton(phrase(Res.string.retry_now), HomeEvent.RetryNow(state.target)),
            details(EventFilter.UPLOAD).single(),
            edit.takeIf { isCustom },
        ),
    )
}

/** Of the position of a node with GPS (FDS-4.6). */
internal fun NodeHint.banner(): Banner {
    val name = Phrase.Verbatim(device)
    return when (this) {
        is NodeHint.SendsPosition -> {
            Banner(
                BannerKey(BannerKind.NODE_HINT, "$device sends"), // no text
                phrase(Res.string.hint_sends, name),
                phrase(Res.string.hint_sends_text),
                listOf(BannerButton(phrase(Res.string.undo), HomeEvent.UndoMode(this))),
            )
        }

        is NodeHint.NoPosition -> {
            val title =
                when (reason) {
                    NoPositionReason.NOT_DECODED -> Res.string.hint_not_decoded
                    NoPositionReason.NO_FIELDS -> Res.string.hint_no_fields
                    NoPositionReason.NO_FIX -> Res.string.hint_no_fix
                }
            val help = BannerButton(phrase(Res.string.what_to_do), HomeEvent.ShowHelp)
            Banner(
                BannerKey(BannerKind.NODE_HINT, device),
                phrase(title, name),
                // Without a fix only waiting helps
                buttons = listOfNotNull(help.takeIf { reason != NoPositionReason.NO_FIX }),
            )
        }
    }
}

/** Steps of 10 s and then of a minute: nobody reads seconds while driving. */
private fun rough(duration: Duration): Phrase =
    time(if (duration < 1.minutes) (duration.inWholeSeconds / STEP * STEP).seconds else duration)

private const val STEP = 10
