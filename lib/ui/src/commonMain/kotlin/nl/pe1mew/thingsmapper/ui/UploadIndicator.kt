// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadActivity
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.upload_no_network
import nl.pe1mew.thingsmapper.ui.resources.upload_off
import nl.pe1mew.thingsmapper.ui.resources.upload_paused
import nl.pe1mew.thingsmapper.ui.resources.upload_queue
import nl.pe1mew.thingsmapper.ui.resources.upload_rejected
import nl.pe1mew.thingsmapper.ui.resources.upload_retry
import nl.pe1mew.thingsmapper.ui.resources.upload_sending
import nl.pe1mew.thingsmapper.ui.resources.upload_wait_wifi
import kotlin.time.Duration.Companion.seconds

/** From the most serious one down (FDS-9.1). */
private val seriousness =
    listOf(
        UploadActivity.PAUSED,
        UploadActivity.WAITING_FOR_NETWORK,
        UploadActivity.WAITING_FOR_WIFI,
        UploadActivity.RETRYING,
        UploadActivity.SENDING,
        UploadActivity.IDLE,
        UploadActivity.OFF,
    )

/** The more serious state of the [targets]; [rejected] counts from the start of the session (FDS-9.1). */
internal fun uploadIndicator(
    targets: Map<TargetId, UploadStatus>,
    rejected: Map<TargetId, Int>,
    now: EpochNanos,
): Indicator {
    val refused = rejected.filterKeys { targets[it]?.isOn == true }.values.maxOrNull() ?: 0
    val worst = targets.values.minByOrNull { seriousness.indexOf(it.activity) }
    return when {
        worst == null -> uploadIndicator(phrase(Res.string.upload_off), Tone.NEUTRAL)
        refused > 0 -> uploadIndicator(phrase(Res.string.upload_rejected, phrase(refused)), Tone.ERROR)
        else -> worst.indicator(now)
    }
}

/** Of one target, as its detail shows it. */
internal fun uploadIndicator(
    status: UploadStatus,
    rejected: Int,
    now: EpochNanos,
): Indicator = uploadIndicator(mapOf(status.state.target to status), mapOf(status.state.target to rejected), now)

private val UploadStatus.isOn get() = activity != UploadActivity.OFF

private fun UploadStatus.indicator(now: EpochNanos): Indicator {
    val count = phrase(waiting)
    return when (activity) {
        UploadActivity.OFF -> {
            uploadIndicator(phrase(Res.string.upload_off), Tone.NEUTRAL)
        }

        UploadActivity.IDLE -> {
            uploadIndicator(phrase(Res.string.upload_queue, count), Tone.OK).copy(brief = count)
        }

        UploadActivity.SENDING -> {
            uploadIndicator(phrase(Res.string.upload_sending, count), Tone.NEUTRAL).copy(brief = count)
        }

        UploadActivity.RETRYING -> {
            val wait = nextAttemptAt?.let { it - now } ?: 0.seconds
            uploadIndicator(phrase(Res.string.upload_retry, time(wait)), Tone.WARN)
        }

        UploadActivity.WAITING_FOR_NETWORK -> {
            uploadIndicator(phrase(Res.string.upload_no_network, count), Tone.WARN)
        }

        // The user has chosen this
        UploadActivity.WAITING_FOR_WIFI -> {
            uploadIndicator(phrase(Res.string.upload_wait_wifi, count), Tone.NEUTRAL)
        }

        UploadActivity.PAUSED -> {
            uploadIndicator(phrase(Res.string.upload_paused), Tone.WARN)
        }
    }
}

private fun uploadIndicator(
    state: Phrase,
    tone: Tone,
) = Indicator(IndicatorKind.UPLOAD, state, tone)
