// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.export_failed
import nl.pe1mew.thingsmapper.ui.resources.export_save
import nl.pe1mew.thingsmapper.ui.resources.report_messages
import nl.pe1mew.thingsmapper.ui.resources.report_messages_help
import nl.pe1mew.thingsmapper.ui.resources.report_redaction
import nl.pe1mew.thingsmapper.ui.resources.report_text
import nl.pe1mew.thingsmapper.ui.resources.report_title
import nl.pe1mew.thingsmapper.ui.resources.report_utc
import org.jetbrains.compose.resources.stringResource

/** What goes into a bug report, before it is saved (FDS-13.2). */
@Composable
internal fun ReportSheet(
    step: ReportStep,
    on: (DiagnosticsAction) -> Unit,
) {
    val save: @Composable ColumnScope.() -> Unit = {
        if (step.hasFailed) Note(stringResource(Res.string.export_failed), isWarning = true)
        Row {
            PageButton(stringResource(Res.string.export_save), isMain = true) { on(DiagnosticsAction.SaveReport) }
        }
    }
    Sheet(stringResource(Res.string.report_title), { on(DiagnosticsAction.CloseReport) }, save) {
        Text(stringResource(Res.string.report_text), style = MaterialTheme.typography.bodyMedium)
        CheckRow(
            stringResource(Res.string.report_messages),
            stringResource(Res.string.report_messages_help),
            step.withMessages,
        ) { on(DiagnosticsAction.IncludeMessages(it)) }
        Note(stringResource(Res.string.report_redaction))
        Note(stringResource(Res.string.report_utc))
    }
}
