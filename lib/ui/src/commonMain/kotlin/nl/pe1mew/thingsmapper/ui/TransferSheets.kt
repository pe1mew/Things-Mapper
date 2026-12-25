// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.ProfileReading
import nl.pe1mew.thingsmapper.core.text
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.code_of
import nl.pe1mew.thingsmapper.ui.resources.code_text
import nl.pe1mew.thingsmapper.ui.resources.code_too_large
import nl.pe1mew.thingsmapper.ui.resources.export_failed
import nl.pe1mew.thingsmapper.ui.resources.export_save
import nl.pe1mew.thingsmapper.ui.resources.export_text
import nl.pe1mew.thingsmapper.ui.resources.export_title
import nl.pe1mew.thingsmapper.ui.resources.import_newer
import nl.pe1mew.thingsmapper.ui.resources.import_no_profile
import nl.pe1mew.thingsmapper.ui.resources.import_not_in_build
import nl.pe1mew.thingsmapper.ui.resources.import_wrong
import nl.pe1mew.thingsmapper.ui.resources.include
import nl.pe1mew.thingsmapper.ui.resources.include_key
import nl.pe1mew.thingsmapper.ui.resources.include_key_off
import nl.pe1mew.thingsmapper.ui.resources.include_key_on
import nl.pe1mew.thingsmapper.ui.resources.include_key_question
import nl.pe1mew.thingsmapper.ui.resources.include_key_text
import nl.pe1mew.thingsmapper.ui.resources.no
import nl.pe1mew.thingsmapper.ui.resources.open_other_file
import nl.pe1mew.thingsmapper.ui.resources.source
import org.jetbrains.compose.resources.stringResource

/** What the [step] of a transfer shows above the list of profiles (SCR-07). */
@Composable
internal fun TransferSheets(
    step: TransferStep,
    on: (TransferEvent) -> Unit,
) = when (step) {
    is TransferStep.Export -> ExportSheet(step, on)
    is TransferStep.Code -> CodeSheet(step, on)
    is TransferStep.Import -> ImportSheet(step, on)
    is TransferStep.Refused -> RefusedQuestion(step, on)
}

@Composable
private fun ExportSheet(
    step: TransferStep.Export,
    on: (TransferEvent) -> Unit,
) = Sheet(stringResource(Res.string.export_title, step.profile.name), { on(TransferEvent.Close) }) {
    Text(stringResource(Res.string.export_text), style = MaterialTheme.typography.bodyMedium)
    IncludeKey(step.key, on)
    if (step.hasFailed) Warning(stringResource(Res.string.export_failed))
    Row { PageButton(stringResource(Res.string.export_save), isMain = true) { on(TransferEvent.Write) } }
}

@Composable
private fun CodeSheet(
    step: TransferStep.Code,
    on: (TransferEvent) -> Unit,
) = Sheet(step.profile.name, { on(TransferEvent.Close) }) {
    val words: @Composable ColumnScope.() -> Unit = {
        Text(stringResource(Res.string.code_text), style = MaterialTheme.typography.bodyMedium)
        IncludeKey(step.key, on)
    }
    val picture = step.picture
    val name = stringResource(Res.string.code_of, step.profile.name)
    if (picture != null && picture.code == null) {
        Warning(stringResource(Res.string.code_too_large))
        IncludeKey(step.key, on)
    } else if (LocalIsPhone.current) {
        val place = Modifier.fillMaxWidth().aspectRatio(1f)
        picture?.code?.let { QrPicture(it, name, place) }
        words()
    } else {
        // On the kiosk both have to fit in 480 dp
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val place = Modifier.size(300.dp)
            picture?.code?.let { QrPicture(it, name, place) }
            Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp), content = words)
        }
    }
}

/** Only after a warning, and not there when the profile has no key. */
@Composable
private fun IncludeKey(
    key: KeyChoice,
    on: (TransferEvent) -> Unit,
) {
    if (!key.exists) return
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(key.isIncluded, role = Role.Checkbox) { on(TransferEvent.IncludeKey(it)) }
            .heightIn(min = LocalMeasures.current.target),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Checkbox(key.isIncluded, null)
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.include_key), style = MaterialTheme.typography.bodyLarge)
            val help = if (key.isIncluded) Res.string.include_key_on else Res.string.include_key_off
            val colour = LocalColours.current.run { if (key.isIncluded) warnText else onSurfaceVariant }
            Text(stringResource(help), color = colour, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (key.isAsked) {
        Question(
            stringResource(Res.string.include_key_question),
            stringResource(Res.string.include),
            { on(TransferEvent.Answer(false)) },
            stringResource(Res.string.include_key_text),
        ) { on(TransferEvent.Answer(true)) }
    }
}

@Composable
private fun Warning(text: String) =
    Text(text, color = LocalColours.current.warnText, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun RefusedQuestion(
    step: TransferStep.Refused,
    on: (TransferEvent) -> Unit,
) {
    val reading = step.reading
    val words =
        when (reading) {
            is ProfileReading.Newer -> {
                phrase(Res.string.import_newer)
            }

            is ProfileReading.NotInBuild -> {
                phrase(Res.string.import_not_in_build, Phrase.Verbatim(reading.type))
            }

            is ProfileReading.Wrong -> {
                phrase(Res.string.import_wrong, Phrase.Verbatim(reading.members.joinToString()))
            }

            is ProfileReading.NoProfile, is ProfileReading.Found -> {
                phrase(Res.string.import_no_profile)
            }
        }
    Question(
        words.text(),
        stringResource(Res.string.open_other_file),
        { on(TransferEvent.Close) },
        step.source,
        stringResource(Res.string.close),
    ) { on(TransferEvent.Open) }
}
