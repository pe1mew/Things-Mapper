// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.defaultExperimentName
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.accuracy_warning
import nl.pe1mew.thingsmapper.ui.resources.approximate
import nl.pe1mew.thingsmapper.ui.resources.approximate_help
import nl.pe1mew.thingsmapper.ui.resources.experiment
import nl.pe1mew.thingsmapper.ui.resources.experiment_help
import nl.pe1mew.thingsmapper.ui.resources.experiment_name_help
import nl.pe1mew.thingsmapper.ui.resources.field_name
import nl.pe1mew.thingsmapper.ui.resources.late_after
import nl.pe1mew.thingsmapper.ui.resources.late_after_help
import nl.pe1mew.thingsmapper.ui.resources.limits
import nl.pe1mew.thingsmapper.ui.resources.merge_duplicates
import nl.pe1mew.thingsmapper.ui.resources.merge_duplicates_help
import nl.pe1mew.thingsmapper.ui.resources.next_session
import nl.pe1mew.thingsmapper.ui.resources.oldest_position
import nl.pe1mew.thingsmapper.ui.resources.oldest_position_help
import nl.pe1mew.thingsmapper.ui.resources.over_metres
import nl.pe1mew.thingsmapper.ui.resources.source_question
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** The source of the position, what the next session is for, and the limits of a position. */
@Composable
internal fun MappingPage(
    parts: SettingsParts,
    form: MappingForm,
) = SettingsPageOf(parts) {
    GroupTitle(stringResource(Res.string.source_question))
    SourceCard(parts, form)
    parts.facts.position?.let { StatusCard(it, parts.values) }
    val source = parts.facts.offers.find { it.id == parts.values[ReceiverSettings.source] }
    if (source?.canApproximate == true) {
        val help = stringResource(Res.string.approximate_help)
        FlagRow(parts, ReceiverSettings.approximate, stringResource(Res.string.approximate), help)
    }
    GroupTitle(stringResource(Res.string.next_session))
    val isExperiment = MappingSettings.isExperiment
    FlagRow(parts, isExperiment, stringResource(Res.string.experiment), stringResource(Res.string.experiment_help))
    if (parts.values[isExperiment]) ExperimentName(parts, form)
    val limits = with(MappingSettings) { listOf(freshnessWindow, liveThreshold, accuracyWarning, mergeDuplicates) }
    if (limits.any(parts.values::isShown)) Limits(parts)
}

@Composable
private fun ExperimentName(
    parts: SettingsParts,
    form: MappingForm,
) {
    val key = MappingSettings.experimentName
    val usual = defaultExperimentName(InstallationId(parts.facts.installation))
    if (parts.values.isFixed(key)) {
        Note(parts.values[key].ifEmpty { usual })
    } else {
        val help = stringResource(Res.string.experiment_name_help, usual)
        PlainField(form.experiment, stringResource(Res.string.field_name), look = FieldLook(help))
    }
}

@Composable
private fun Limits(parts: SettingsParts) {
    GroupTitle(stringResource(Res.string.limits))
    val seconds = { number: Int -> time(number.seconds) }

    fun List<Int>.with(unit: (Int) -> Phrase) = map { it to unit(it) }
    with(MappingSettings) {
        val oldest = stringResource(Res.string.oldest_position)
        val why = stringResource(Res.string.oldest_position_help)
        NumberRow(parts, freshnessWindow, oldest, windows.with(seconds), seconds, why)
        val late = stringResource(Res.string.late_after)
        val lateHelp = stringResource(Res.string.late_after_help)
        NumberRow(parts, liveThreshold, late, thresholds.with(seconds), seconds, lateHelp)
        val metres = { number: Int -> phrase(Res.string.over_metres, phrase(number)) }
        val accuracy = stringResource(Res.string.accuracy_warning)
        NumberRow(parts, accuracyWarning, accuracy, accuracies.with(metres), metres)
        val merge = stringResource(Res.string.merge_duplicates)
        FlagRow(parts, mergeDuplicates, merge, stringResource(Res.string.merge_duplicates_help))
    }
}

/** In seconds, within the ranges of FDS-4.2. */
private val windows = listOf(5, 10, 15, 20, 30)
private val thresholds = listOf(5, 10, 20, 30, 60)

/** In metres. From 15 m on ttnmapper.org takes no position at all (FDS-10.5). */
private val accuracies = listOf(5, 10, 15, 20, 50)
