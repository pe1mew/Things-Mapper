// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.indicator_link
import nl.pe1mew.thingsmapper.ui.resources.indicator_packet
import nl.pe1mew.thingsmapper.ui.resources.indicator_position
import nl.pe1mew.thingsmapper.ui.resources.indicator_upload
import nl.pe1mew.thingsmapper.ui.resources.link_connected
import nl.pe1mew.thingsmapper.ui.resources.link_connecting
import nl.pe1mew.thingsmapper.ui.resources.link_error
import nl.pe1mew.thingsmapper.ui.resources.link_no_node
import nl.pe1mew.thingsmapper.ui.resources.link_no_profile
import nl.pe1mew.thingsmapper.ui.resources.link_ready
import nl.pe1mew.thingsmapper.ui.resources.link_reconnecting
import nl.pe1mew.thingsmapper.ui.resources.packet_gateways
import nl.pe1mew.thingsmapper.ui.resources.packet_late
import nl.pe1mew.thingsmapper.ui.resources.packet_no_gateway
import nl.pe1mew.thingsmapper.ui.resources.packet_none
import nl.pe1mew.thingsmapper.ui.resources.packet_pb_only
import nl.pe1mew.thingsmapper.ui.resources.position_accuracy_unknown
import nl.pe1mew.thingsmapper.ui.resources.position_fixed
import nl.pe1mew.thingsmapper.ui.resources.position_location_off
import nl.pe1mew.thingsmapper.ui.resources.position_no_source
import nl.pe1mew.thingsmapper.ui.resources.position_node
import nl.pe1mew.thingsmapper.ui.resources.position_none
import nl.pe1mew.thingsmapper.ui.resources.position_satellites
import nl.pe1mew.thingsmapper.ui.resources.position_searching
import nl.pe1mew.thingsmapper.ui.resources.position_stale
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The live indicators (FDS-9.1); [label] is for a screen reader. */
internal enum class IndicatorKind(
    val icon: Symbol,
    val label: StringResource,
) {
    LINK(Symbol.LINK, Res.string.indicator_link),
    POSITION(Symbol.POSITION, Res.string.indicator_position),
    PACKET(Symbol.PACKET, Res.string.indicator_packet),
    UPLOAD(Symbol.UPLOAD, Res.string.indicator_upload),
}

/**
 * What an indicator says (04 GUI design, section 2.4). Where room is short the [name] is shortened, never the [state],
 * and the bar says only what is in [brief].
 */
@Immutable
internal data class Indicator(
    val kind: IndicatorKind,
    val state: Phrase,
    val tone: Tone,
    val name: String? = null,
    val brief: Phrase = state,
) {
    val full: Phrase get() = if (name == null) state else joined(listOf(Phrase.Verbatim(name), state))

    val isBriefName: Boolean get() = name != null && brief == Phrase.Verbatim(name)
}

/** [links] are those of the session, empty without one; [hasFailed] when a link has ended it. */
internal fun linkIndicator(
    profile: Profile?,
    links: Collection<LinkState>,
    hasFailed: Boolean = false,
): Indicator {
    fun indicator(
        state: Phrase,
        tone: Tone,
    ) = Indicator(IndicatorKind.LINK, state, tone, profile?.name)

    /** Nothing to tell but the name. */
    fun Indicator.byName() = if (name == null) this else copy(brief = Phrase.Verbatim(name))

    val retry = links.filterIsInstance<LinkState.Backoff>().maxOfOrNull { it.attempt }
    return when {
        profile == null -> indicator(phrase(Res.string.link_no_profile), Tone.NEUTRAL)
        hasFailed || links.any { it is LinkState.Failed } -> indicator(phrase(Res.string.link_error), Tone.ERROR)
        retry != null -> indicator(phrase(Res.string.link_reconnecting, phrase(retry)), Tone.WARN)
        links.any { it != LinkState.Connected } -> indicator(phrase(Res.string.link_connecting), Tone.NEUTRAL)
        links.isNotEmpty() -> indicator(phrase(Res.string.link_connected), Tone.OK).byName()
        !profile.hasNode -> indicator(phrase(Res.string.link_no_node), Tone.NEUTRAL)
        else -> indicator(phrase(Res.string.link_ready), Tone.NEUTRAL).byName()
    }
}

internal val Profile.hasNode get() = allNodes || deviceIds.isNotEmpty()

/** The position of the app; [now] is on the time scale of its fixes, [poorAboveM] the threshold of FDS-12.2. */
internal fun positionIndicator(
    position: PositionState,
    now: EpochNanos,
    poorAboveM: Double = 10.0,
): Indicator =
    when (position) {
        is PositionState.Searching -> positionIndicator(phrase(Res.string.position_searching), Tone.NEUTRAL)
        is PositionState.Stale -> staleIndicator(now - position.fix.time)
        is PositionState.NoSource -> noSourceIndicator(position.problem)
        is PositionState.Current -> with(position.fix) { fixIndicator(source, accuracyM, satellites, poorAboveM) }
    }

/** In a session that does not use the position of the app: what the [last] message of the node says (FDS-4.6). */
internal fun nodePositionIndicator(last: NodePosition?): Indicator =
    when (last) {
        null -> {
            positionIndicator(phrase(Res.string.position_node), Tone.NEUTRAL)
        }

        is NodePosition.Found -> {
            val satellites = last.satellites?.let { phrase(Res.string.position_satellites, phrase(it)) }
            positionIndicator(joined(listOfNotNull(phrase(Res.string.position_node), satellites)), Tone.OK)
        }

        is NodePosition.Missing -> {
            positionIndicator(phrase(Res.string.position_none), Tone.WARN)
        }
    }

internal fun SettingsStore.accuracyWarning(): Double = observe(MappingSettings.accuracyWarning).value.toDouble()

private fun positionIndicator(
    state: Phrase,
    tone: Tone,
) = Indicator(IndicatorKind.POSITION, state, tone)

private fun staleIndicator(age: Duration) = positionIndicator(phrase(Res.string.position_stale, time(age)), Tone.WARN)

private fun noSourceIndicator(problem: SourceProblem?) =
    when (problem) {
        SourceProblem.NO_PERMISSION, SourceProblem.SWITCHED_OFF -> {
            positionIndicator(phrase(Res.string.position_location_off), Tone.WARN)
        }

        else -> {
            positionIndicator(phrase(Res.string.position_no_source), Tone.NEUTRAL)
        }
    }

private fun fixIndicator(
    source: PositionLabel,
    accuracyM: Double?,
    satellites: Int?,
    poorAboveM: Double,
): Indicator {
    val seen = satellites?.let { phrase(Res.string.position_satellites, phrase(it)) }
    return when {
        source == PositionLabel.MANUAL -> {
            positionIndicator(phrase(Res.string.position_fixed), Tone.OK)
        }

        accuracyM == null -> {
            positionIndicator(phrase(Res.string.position_accuracy_unknown), Tone.WARN)
        }

        else -> {
            val tone = if (accuracyM > poorAboveM) Tone.WARN else Tone.OK
            positionIndicator(joined(listOfNotNull(distance(accuracyM), seen)), tone).copy(brief = distance(accuracyM))
        }
    }
}

/** The [last] packet, [age] after it arrived; it warns after [alertAfter] without another one. */
internal fun packetIndicator(
    last: Measurement?,
    age: Duration,
    alertAfter: Duration = 5.minutes,
): Indicator {
    if (last == null) return Indicator(IndicatorKind.PACKET, phrase(Res.string.packet_none), Tone.NEUTRAL)
    val delay = last.deliveryDelayMs?.milliseconds.takeIf { MeasurementFlag.LATE in last.flags }
    val rssi =
        last.receptions
            .mapNotNull { it.rssi?.value }
            .maxOrNull()
            ?.let(::dbm)
    val parts =
        when {
            delay != null -> listOfNotNull(phrase(Res.string.packet_late, time(delay)), rssi)
            last.pbOnly -> listOfNotNull(phrase(Res.string.packet_pb_only), rssi)
            last.receptions.isEmpty() -> listOf(time(age), phrase(Res.string.packet_no_gateway))
            else -> listOfNotNull(time(age), rssi, gateways(last.receptions.size))
        }
    val tone = if (delay != null || age > alertAfter) Tone.WARN else Tone.NEUTRAL
    val brief =
        when {
            // What is wrong comes first, then the level
            delay != null || tone == Tone.WARN -> parts.first()

            else -> rssi ?: parts.last()
        }
    return Indicator(IndicatorKind.PACKET, joined(parts), tone, brief = brief)
}

private fun gateways(count: Int) = phrase(Res.string.packet_gateways, phrase(count))
