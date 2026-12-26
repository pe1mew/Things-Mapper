// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.Place
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.ago
import nl.pe1mew.thingsmapper.ui.resources.altitude
import nl.pe1mew.thingsmapper.ui.resources.baud
import nl.pe1mew.thingsmapper.ui.resources.choose
import nl.pe1mew.thingsmapper.ui.resources.field_port
import nl.pe1mew.thingsmapper.ui.resources.fixed_position
import nl.pe1mew.thingsmapper.ui.resources.fixed_position_help
import nl.pe1mew.thingsmapper.ui.resources.hdop
import nl.pe1mew.thingsmapper.ui.resources.latitude
import nl.pe1mew.thingsmapper.ui.resources.longitude
import nl.pe1mew.thingsmapper.ui.resources.no_place
import nl.pe1mew.thingsmapper.ui.resources.no_receiver_found
import nl.pe1mew.thingsmapper.ui.resources.play_services_help
import nl.pe1mew.thingsmapper.ui.resources.play_services_missing
import nl.pe1mew.thingsmapper.ui.resources.position_location_off
import nl.pe1mew.thingsmapper.ui.resources.profile_of_file
import nl.pe1mew.thingsmapper.ui.resources.source_in_use
import nl.pe1mew.thingsmapper.ui.resources.source_no_right
import nl.pe1mew.thingsmapper.ui.resources.source_not_allowed
import nl.pe1mew.thingsmapper.ui.resources.source_not_chosen
import nl.pe1mew.thingsmapper.ui.resources.source_not_connected
import nl.pe1mew.thingsmapper.ui.resources.source_searching
import nl.pe1mew.thingsmapper.ui.resources.source_unreadable
import nl.pe1mew.thingsmapper.ui.resources.speed
import nl.pe1mew.thingsmapper.ui.resources.use_centre
import nl.pe1mew.thingsmapper.ui.resources.use_place
import org.jetbrains.compose.resources.stringResource

/** *Where does the position come from?* with the fields of the answer (04 GUI design, SCR-09; FDS-4.1). */
@Composable
internal fun SourceCard(
    parts: SettingsParts,
    form: MappingForm,
) = Card {
    val key = ReceiverSettings.source
    val source = if (form.isPlacing) ReceiverSettings.MANUAL else parts.values[key]
    val canChoose = !parts.values.isFixed(key)
    val choose = { id: String -> if (canChoose) ({ parts.on(SettingsEvent.ChooseSource(id)) }) else null }
    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).selectableGroup()) {
        for (offer in parts.facts.offers) {
            val help = stringResource(Res.string.play_services_help).takeIf { offer.label == PositionLabel.FUSED }
            RadioRow(offer.label.words().text(), source == offer.id, help, choose(offer.id))
            if (source == offer.id && offer.label == PositionLabel.NMEA) Ports(parts, offer.ports)
        }
        val manual = ReceiverSettings.MANUAL
        val help = stringResource(Res.string.fixed_position_help)
        RadioRow(stringResource(Res.string.fixed_position), source == manual, help, choose(manual))
        if (source == manual) Place(parts, form, canChoose)
        if (!canChoose) Note(stringResource(Res.string.profile_of_file))
    }
}

@Composable
private fun Ports(
    parts: SettingsParts,
    found: List<String>,
) {
    val port = parts.values[ReceiverSettings.port]
    val change = parts.change(ReceiverSettings.port)
    // One that is unplugged stays in the list
    val ports = if (port.isEmpty() || port in found) found else listOf(port) + found
    if (ports.isEmpty()) {
        Note(stringResource(Res.string.no_receiver_found), isWarning = true)
    } else {
        val none = listOf("" to stringResource(Res.string.choose)).takeIf { port.isEmpty() }.orEmpty()
        val names = none + ports.map { it to portName(it).text() }
        val choose = change?.let { { chosen: String -> if (chosen.isNotEmpty()) it(chosen) } }
        ChoiceRow(stringResource(Res.string.field_port), names, port, onChoose = choose)
    }
    val unit = { baud: Int -> phrase(Res.string.baud, phrase(baud)) }
    NumberRow(parts, ReceiverSettings.baud, stringResource(Res.string.speed), speeds.map { it to unit(it) }, unit)
}

@Composable
private fun Place(
    parts: SettingsParts,
    form: MappingForm,
    canChange: Boolean,
) {
    if (!canChange) return
    val number = FieldLook(keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    PlainField(form.latitude, stringResource(Res.string.latitude), look = number)
    PlainField(form.longitude, stringResource(Res.string.longitude), look = number)
    PlainField(form.altitude, stringResource(Res.string.altitude), look = number)
    val centre = parts.centre()
    if (centre != null) {
        Link(stringResource(Res.string.use_centre)) { form.moveTo(centre.first, centre.second) }
    }
    val isNew = form.isChanged || parts.values[ReceiverSettings.source] != ReceiverSettings.MANUAL
    val isTyped = listOf(form.latitude, form.longitude).all { it.text.isNotBlank() }
    if (isTyped && form.place == null) Note(stringResource(Res.string.no_place), isWarning = true)
    PageButtons {
        PageButton(stringResource(Res.string.use_place), isMain = true, isNew && form.place != null) {
            parts.on(SettingsEvent.Save)
        }
    }
}

/** What the source brings now, or what is wrong with it; under the [name] of the source all that a fix tells. */
@Composable
internal fun StatusCard(
    status: PositionStatus,
    values: SettingValues,
    name: Phrase? = null,
) = Card {
    val (words, tone) = status.words(values)
    val fix = status.position.fix
    Row(
        Modifier.padding(12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        ToneDot(tone)
        Column {
            name?.let { Note((fix?.source?.words() ?: it).text()) }
            Text(words.text(), style = MaterialTheme.typography.bodyLarge)
            fix?.let { Note(coordinates(it.lat, it.lon).text()) }
            val hdop = fix?.hdop?.takeIf { name != null }
            hdop?.let { Note(phrase(Res.string.hdop, decimal(it)).text()) }
        }
    }
}

internal fun PositionStatus.words(values: SettingValues): Pair<Phrase, Tone> =
    when (position) {
        is PositionState.Searching -> {
            phrase(Res.string.source_searching) to Tone.NEUTRAL
        }

        is PositionState.NoSource -> {
            position.problem.words(values) to Tone.WARN
        }

        is PositionState.Current -> {
            val indicator = positionIndicator(position, now, values[MappingSettings.accuracyWarning].toDouble())
            val age = phrase(Res.string.ago, time(now - position.fix.time))
            val isFixed = position.fix.source == PositionLabel.MANUAL
            joined(listOfNotNull(indicator.state, age.takeUnless { isFixed })) to indicator.tone
        }

        is PositionState.Stale -> {
            positionIndicator(position, now).run { state to tone }
        }
    }

private fun SourceProblem?.words(values: SettingValues): Phrase =
    when (this) {
        null, SourceProblem.NOT_CHOSEN -> {
            phrase(Res.string.source_not_chosen)
        }

        SourceProblem.NO_PERMISSION -> {
            // The receiver of a phone has no port
            val hasPort = values[ReceiverSettings.port].isNotEmpty()
            phrase(if (hasPort) Res.string.source_no_right else Res.string.source_not_allowed)
        }

        SourceProblem.SWITCHED_OFF -> {
            phrase(Res.string.position_location_off)
        }

        SourceProblem.NOT_CONNECTED -> {
            phrase(Res.string.source_not_connected)
        }

        SourceProblem.IN_USE -> {
            phrase(Res.string.source_in_use)
        }

        SourceProblem.UNREADABLE -> {
            phrase(Res.string.source_unreadable, phrase(values[ReceiverSettings.baud]))
        }

        SourceProblem.NO_SERVICE -> {
            phrase(Res.string.play_services_missing)
        }
    }

/** Those that receivers use, in baud. */
private val speeds = listOf(4800, 9600, 19_200, 38_400, 57_600, 115_200)
