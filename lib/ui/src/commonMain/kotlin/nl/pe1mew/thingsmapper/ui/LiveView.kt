// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.frame_counter
import nl.pe1mew.thingsmapper.ui.resources.kmh
import nl.pe1mew.thingsmapper.ui.resources.mhz
import nl.pe1mew.thingsmapper.ui.resources.packets_many
import nl.pe1mew.thingsmapper.ui.resources.packets_one
import nl.pe1mew.thingsmapper.ui.resources.position_accuracy_unknown
import nl.pe1mew.thingsmapper.ui.resources.position_satellites
import nl.pe1mew.thingsmapper.ui.resources.source_car
import nl.pe1mew.thingsmapper.ui.resources.source_fixed
import nl.pe1mew.thingsmapper.ui.resources.source_receiver
import nl.pe1mew.thingsmapper.ui.resources.source_system
import nl.pe1mew.thingsmapper.ui.resources.uploads_sent
import nl.pe1mew.thingsmapper.ui.resources.uploads_waiting
import nl.pe1mew.thingsmapper.ui.resources.uploads_withheld
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Instant

/** The numbers behind the indicators, for the panel of the desktop and the tiles of the kiosk. */
@Immutable
internal data class LiveView(
    /** The newest uplink of the session. */
    val last: Measurement? = null,
    val age: Duration = Duration.ZERO,
    val fix: Fix? = null,
    val fixAge: Duration = Duration.ZERO,
    /** Since the start of the session; null without one. */
    val running: Duration? = null,
    val summary: SessionSummary? = null,
)

internal val PositionState.fix: Fix?
    get() =
        when (this) {
            is PositionState.Current -> fix
            is PositionState.Stale -> fix
            is PositionState.NoSource, PositionState.Searching -> null
        }

internal val Measurement.bestRssi: Double? get() = receptions.mapNotNull { it.rssi?.value }.maxOrNull()

internal val Measurement.bestSnr: Double? get() = receptions.mapNotNull { it.snr?.value }.maxOrNull()

/** The gateways that received it, each of them once. */
internal val Measurement.gateways: Int get() = receptions.distinctBy { it.networkId to it.gatewayId }.size

internal val Measurement.levelClass: LevelClass get() = LevelClass.of(bestLevel)

/** Such as "mapper-01 · FCnt 2731 · 867.5 MHz · SF7", as far as the network tells. */
internal fun Measurement.words(): Phrase? {
    val counter = fCnt?.let { phrase(Res.string.frame_counter, Phrase.Verbatim("$it")) }
    val parts = listOfNotNull(device.devId?.let(Phrase::Verbatim), counter) + radio.words()
    return parts.ifEmpty { null }?.let(::joined)
}

private fun RadioParams.words(): List<Phrase> =
    listOfNotNull(
        frequency?.let { phrase(Res.string.mhz, decimal(it.value / HZ_PER_MHZ)) },
        spreadingFactor?.let { Phrase.Verbatim("SF$it") },
    )

internal fun packets(count: Long): Phrase =
    phrase(if (count == 1L) Res.string.packets_one else Res.string.packets_many, Phrase.Verbatim("$count"))

/** Such as "121 sent · 2 waiting · 2 withheld", of all targets together; null when nothing was meant for one. */
internal fun SessionSummary.uploadWords(): Phrase? {
    fun count(vararg states: OutboxState) =
        uploads.values
            .sumOf { counts -> states.sumOf { counts[it] ?: 0 } }
            .toInt()
            .takeIf { it > 0 }

    if (uploads.isEmpty()) return null
    val sent = count(OutboxState.DONE) ?: 0
    return joined(
        listOfNotNull(
            phrase(Res.string.uploads_sent, phrase(sent)),
            count(OutboxState.PENDING, OutboxState.IN_FLIGHT)?.let { phrase(Res.string.uploads_waiting, phrase(it)) },
            count(OutboxState.WITHHELD)?.let { phrase(Res.string.uploads_withheld, phrase(it)) },
        ),
    )
}

/** Where a position comes from. */
internal fun PositionLabel.words(): Phrase =
    phrase(
        when (this) {
            PositionLabel.NMEA -> Res.string.source_receiver

            PositionLabel.CAR -> Res.string.source_car

            PositionLabel.MANUAL -> Res.string.source_fixed

            PositionLabel.GPS, PositionLabel.FUSED, PositionLabel.NETWORK, PositionLabel.NODE,
            -> Res.string.source_system
        },
    )

/** Such as "52.00000, 5.00000": in this form other programs can read it. */
internal fun Fix.coordinates(): Phrase = Phrase.Verbatim("${degrees(lat)}, ${degrees(lon)}")

private fun degrees(value: Double): String {
    val parts = kotlin.math.abs((value * DEGREE_PARTS).toLong())
    val sign = if (value < 0 && parts > 0) "-" else ""
    return "$sign${parts / DEGREE_PARTS}.${"${parts % DEGREE_PARTS}".padStart(DEGREE_DECIMALS, '0')}"
}

/** Such as "4 m · 11 sat". */
internal fun Fix.quality(): Phrase {
    val metres = accuracyM?.let(::distance) ?: phrase(Res.string.position_accuracy_unknown)
    return joined(listOfNotNull(metres, satellites?.let { phrase(Res.string.position_satellites, phrase(it)) }))
}

/** Such as "48 km/h · 76°"; null when the source does not tell. */
internal fun Fix.movement(): Phrase? {
    val speed = speed?.let { phrase(Res.string.kmh, whole(it * KMH_PER_MS)) }
    val course = bearing?.let { Phrase.Verbatim("${it.roundToInt()}°") }
    return listOfNotNull(speed, course).ifEmpty { null }?.let(::joined)
}

/** Such as "14:44:12". */
internal fun exactTime(
    at: EpochNanos,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): Phrase {
    val time = Instant.fromEpochSeconds(0, at.value).toLocalDateTime(zone).time
    return Phrase.Verbatim(listOf(time.hour, time.minute, time.second).joinToString(":") { "$it".padStart(2, '0') })
}

private const val HZ_PER_MHZ = 1e6
private const val KMH_PER_MS = 3.6
private const val DEGREE_DECIMALS = 5
private const val DEGREE_PARTS = 100_000L
