// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.pe1mew.thingsmapper.core.Counters
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventKind
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.delay_high
import nl.pe1mew.thingsmapper.ui.resources.delay_late
import nl.pe1mew.thingsmapper.ui.resources.delay_median
import nl.pe1mew.thingsmapper.ui.resources.event_connected
import nl.pe1mew.thingsmapper.ui.resources.event_connecting
import nl.pe1mew.thingsmapper.ui.resources.event_dropped
import nl.pe1mew.thingsmapper.ui.resources.event_fix
import nl.pe1mew.thingsmapper.ui.resources.event_fix_expired
import nl.pe1mew.thingsmapper.ui.resources.event_id_not_guarded
import nl.pe1mew.thingsmapper.ui.resources.event_id_renewed
import nl.pe1mew.thingsmapper.ui.resources.event_interrupted
import nl.pe1mew.thingsmapper.ui.resources.event_left_out
import nl.pe1mew.thingsmapper.ui.resources.event_link_failed
import nl.pe1mew.thingsmapper.ui.resources.event_link_retry
import nl.pe1mew.thingsmapper.ui.resources.event_no_source
import nl.pe1mew.thingsmapper.ui.resources.event_not_started
import nl.pe1mew.thingsmapper.ui.resources.event_searching
import nl.pe1mew.thingsmapper.ui.resources.event_session_failed
import nl.pe1mew.thingsmapper.ui.resources.event_settings_file
import nl.pe1mew.thingsmapper.ui.resources.event_subscribing
import nl.pe1mew.thingsmapper.ui.resources.event_unreadable
import nl.pe1mew.thingsmapper.ui.resources.event_upload_paused
import nl.pe1mew.thingsmapper.ui.resources.event_upload_rejected
import nl.pe1mew.thingsmapper.ui.resources.event_upload_resumed
import nl.pe1mew.thingsmapper.ui.resources.seconds
import nl.pe1mew.thingsmapper.ui.resources.uploads_failed
import nl.pe1mew.thingsmapper.ui.resources.uploads_sent
import nl.pe1mew.thingsmapper.ui.resources.uploads_waiting
import nl.pe1mew.thingsmapper.ui.resources.uploads_withheld
import nl.pe1mew.thingsmapper.ui.resources.withheld_accuracy
import nl.pe1mew.thingsmapper.ui.resources.withheld_hdop
import nl.pe1mew.thingsmapper.ui.resources.withheld_position
import nl.pe1mew.thingsmapper.ui.resources.withheld_satellites
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

internal val EventType.title: StringResource
    get() =
        when (kind) {
            EventKind.APP, EventKind.SESSION -> appTitle
            EventKind.LINK -> linkTitle
            EventKind.POSITION -> positionTitle
            EventKind.UPLOAD -> uploadTitle
            EventKind.PARSE_ERROR, EventKind.QUEUE -> messageTitle
        }

private val EventType.appTitle
    get() =
        when (this) {
            EventType.ID_RENEWED -> Res.string.event_id_renewed
            EventType.ID_NOT_GUARDED -> Res.string.event_id_not_guarded
            EventType.INTERRUPTED -> Res.string.event_interrupted
            EventType.NOT_STARTED -> Res.string.event_not_started
            EventType.SESSION_FAILED -> Res.string.event_session_failed
            else -> Res.string.event_settings_file
        }

private val EventType.linkTitle
    get() =
        when (this) {
            EventType.SUBSCRIBING -> Res.string.event_subscribing
            EventType.CONNECTED -> Res.string.event_connected
            EventType.LINK_RETRY -> Res.string.event_link_retry
            EventType.LINK_FAILED -> Res.string.event_link_failed
            else -> Res.string.event_connecting
        }

private val EventType.positionTitle
    get() =
        when (this) {
            EventType.FIX -> Res.string.event_fix
            EventType.FIX_EXPIRED -> Res.string.event_fix_expired
            EventType.NO_SOURCE -> Res.string.event_no_source
            else -> Res.string.event_searching
        }

private val EventType.uploadTitle
    get() =
        when (this) {
            EventType.UPLOAD_PAUSED -> Res.string.event_upload_paused
            EventType.UPLOAD_RESUMED -> Res.string.event_upload_resumed
            else -> Res.string.event_upload_rejected
        }

private val EventType.messageTitle
    get() =
        when (this) {
            EventType.LEFT_OUT -> Res.string.event_left_out
            EventType.DROPPED -> Res.string.event_dropped
            else -> Res.string.event_unreadable
        }

private val good = setOf(EventType.CONNECTED, EventType.FIX, EventType.UPLOAD_RESUMED)
private val bad = setOf(EventType.SESSION_FAILED, EventType.LINK_FAILED)
private val neutral =
    setOf(EventType.SETTINGS_FILE, EventType.CONNECTING, EventType.SUBSCRIBING, EventType.SEARCHING, null)

internal val EventType?.tone: Tone
    get() =
        when (this) {
            in good -> Tone.OK
            in bad -> Tone.ERROR
            in neutral -> Tone.NEUTRAL
            else -> Tone.WARN
        }

internal val WithheldReason.title: StringResource
    get() =
        when (this) {
            WithheldReason.SATELLITES -> Res.string.withheld_satellites
            WithheldReason.ACCURACY -> Res.string.withheld_accuracy
            WithheldReason.HDOP -> Res.string.withheld_hdop
            WithheldReason.POSITION -> Res.string.withheld_position
        }

/** Such as "121 sent · 2 waiting · 1 failed · 2 withheld". */
internal fun TargetCounts.words(): Phrase {
    fun count(vararg states: OutboxState) = phrase(states.sumOf { uploads[it] ?: 0 }.toInt())
    return joined(
        listOf(
            phrase(Res.string.uploads_sent, count(OutboxState.DONE)),
            phrase(Res.string.uploads_waiting, count(OutboxState.PENDING, OutboxState.IN_FLIGHT, OutboxState.RETRY)),
            phrase(Res.string.uploads_failed, count(OutboxState.REJECTED, OutboxState.EXPIRED)),
            phrase(Res.string.uploads_withheld, count(OutboxState.WITHHELD)),
        ),
    )
}

/** Such as "median 0.8 s · 95 % within 2.1 s · 4 late"; null before the first uplink with a time. */
internal fun Counters.delayWords(): Phrase? {
    fun seconds(ms: Long) = phrase(Res.string.seconds, decimal(ms / MS_PER_SECOND))
    val median = delays.medianMs?.let(::seconds) ?: return null
    val high = delays.percentile95Ms?.let(::seconds) ?: median
    val late = phrase(Res.string.delay_late, Phrase.Verbatim("$late"))
    return joined(listOf(phrase(Res.string.delay_median, median), phrase(Res.string.delay_high, high), late))
}

/** Such as `2026-12-25`, which reads the same in every language. */
internal fun localDay(
    at: EpochNanos,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String = "${Instant.fromEpochSeconds(0, at.value).toLocalDateTime(zone).date}"

private const val MS_PER_SECOND = 1000.0
