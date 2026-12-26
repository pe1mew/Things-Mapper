// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.delivery_delay
import nl.pe1mew.thingsmapper.ui.resources.event_other
import nl.pe1mew.thingsmapper.ui.resources.events
import nl.pe1mew.thingsmapper.ui.resources.export_report
import nl.pe1mew.thingsmapper.ui.resources.figure_dropped
import nl.pe1mew.thingsmapper.ui.resources.figure_other_nodes
import nl.pe1mew.thingsmapper.ui.resources.figure_queue
import nl.pe1mew.thingsmapper.ui.resources.figure_received
import nl.pe1mew.thingsmapper.ui.resources.figure_reconnects
import nl.pe1mew.thingsmapper.ui.resources.figure_unreadable
import nl.pe1mew.thingsmapper.ui.resources.last_answer
import nl.pe1mew.thingsmapper.ui.resources.last_session
import nl.pe1mew.thingsmapper.ui.resources.log_debug
import nl.pe1mew.thingsmapper.ui.resources.log_error
import nl.pe1mew.thingsmapper.ui.resources.log_folder
import nl.pe1mew.thingsmapper.ui.resources.log_info
import nl.pe1mew.thingsmapper.ui.resources.log_level
import nl.pe1mew.thingsmapper.ui.resources.log_verbose
import nl.pe1mew.thingsmapper.ui.resources.log_warn
import nl.pe1mew.thingsmapper.ui.resources.no_events
import nl.pe1mew.thingsmapper.ui.resources.no_session_yet
import nl.pe1mew.thingsmapper.ui.resources.position_source
import nl.pe1mew.thingsmapper.ui.resources.public_map
import nl.pe1mew.thingsmapper.ui.resources.screen_diagnostics
import nl.pe1mew.thingsmapper.ui.resources.settings_server
import nl.pe1mew.thingsmapper.ui.resources.this_session
import nl.pe1mew.thingsmapper.ui.resources.withheld_for
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** SCR-10. The log level is a setting, so that [settings] come along. */
@Composable
internal fun DiagnosticsScreen(
    state: DiagnosticsState,
    on: (DiagnosticsAction) -> Unit,
    settings: SettingsParts,
) {
    // The frame of the kiosk has the title already
    val title = stringResource(Res.string.screen_diagnostics).takeUnless { settings.isKiosk }
    val export: @Composable ColumnScope.() -> Unit = {
        Row {
            PageButton(stringResource(Res.string.export_report), isMain = true) { on(DiagnosticsAction.OpenReport) }
        }
    }
    val rows = remember(state.events) { state.events.orEmpty().withDays() }
    LongPage(title, settings.place.room, foot = export.takeIf { state.hasFiles }) {
        item { SessionFigures(state, settings.isKiosk) }
        for (target in state.targets) item { TargetCard(target) }
        state.position?.let {
            item { GroupTitle(stringResource(Res.string.position_source)) }
            item { StatusCard(it, settings.values, sourceName(settings.values, settings.facts.sources)) }
        }
        state.logs?.let { item { LogLevelRow(settings, it) } }
        item { GroupTitle(stringResource(Res.string.events)) }
        item { Filters(state.filter, settings.isKiosk) { on(DiagnosticsAction.Show(it)) } }
        if (state.events?.isEmpty() == true) item { Note(stringResource(Res.string.no_events)) }
        items(rows) { row ->
            when (row) {
                is EventRow.Day -> Note(row.date)
                is EventRow.Entry -> EventLines(row.event)
            }
        }
    }
    state.report?.let { ReportSheet(it, on) }
}

@Composable
private fun SessionFigures(
    state: DiagnosticsState,
    isKiosk: Boolean,
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val name = if (state.isMapping) Res.string.this_session else Res.string.last_session
    GroupTitle(stringResource(name))
    val counters = state.counters
    if (counters == null) {
        Note(stringResource(Res.string.no_session_yet))
        return@Column
    }
    FigureGrid(
        listOf(
            Res.string.figure_received to counters.messages,
            Res.string.figure_other_nodes to counters.notMapped,
            Res.string.figure_unreadable to counters.parseErrors,
            Res.string.figure_dropped to counters.dropped,
            Res.string.figure_queue to counters.queueDepth.toLong(),
            Res.string.figure_reconnects to counters.reconnects,
        ),
        isKiosk,
    )
    counters.delayWords()?.let {
        Text(stringResource(Res.string.delivery_delay), style = MaterialTheme.typography.bodyLarge)
        Note(it.text())
    }
}

@Composable
private fun FigureGrid(
    figures: List<Pair<StringResource, Long>>,
    isKiosk: Boolean,
) = BoxWithConstraints {
    val columns =
        when {
            isLargePrint() -> 2
            maxWidth >= ONE_ROW && !isKiosk -> figures.size
            else -> THREE
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in figures.chunked(columns)) {
            Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) {
                for ((name, count) in row) {
                    Card(Modifier.weight(1f).fillMaxHeight()) {
                        Column(Modifier.padding(10.dp).semantics(mergeDescendants = true) {}) {
                            ShrinkingText("$count", MaterialTheme.typography.titleLarge)
                            ShrinkingText(
                                stringResource(name),
                                MaterialTheme.typography.labelMedium.copy(LocalColours.current.onSurfaceVariant),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetCard(target: TargetCounts) =
    Card {
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(2.dp)) {
            val state = target.status.state
            val name = if (state.target == TargetId.CUSTOM) Res.string.settings_server else Res.string.public_map
            Text(stringResource(name), style = MaterialTheme.typography.titleSmall)
            Text(target.words().text(), style = MaterialTheme.typography.bodyMedium)
            if (target.withheld.isNotEmpty()) {
                val reasons =
                    target.withheld.map { (reason, count) -> phrase(reason.title, Phrase.Verbatim("$count")) }
                Note(stringResource(Res.string.withheld_for, joined(reasons).text()))
            }
            target.status.banner()?.let { Note(listOfNotNull(it.title, it.text).map { it.text() }.joinToString(". ")) }
            val answer = state.lastStatus
            val at = state.lastAttemptAt
            if (answer != null && at != null) {
                Note(stringResource(Res.string.last_answer, answer, "${localDay(at)} ${exactTime(at).text()}"))
            }
        }
    }

@Composable
private fun LogLevelRow(
    settings: SettingsParts,
    folder: String,
) = Column {
    val key = AppSettings.logLevel
    if (settings.values.isShown(key)) {
        val chosen = settings.values[key]
        val levels = LogLevel.entries.filter { it != LogLevel.VERBOSE || it == chosen }
        val names = levels.map { it to stringResource(it.title) }
        val help = settings.help(key, stringResource(Res.string.log_folder, folder))
        ChoiceRow(stringResource(Res.string.log_level), names, chosen, help, settings.change(key))
    } else {
        Hidden(settings, 1)
    }
}

private val LogLevel.title: StringResource
    get() =
        when (this) {
            LogLevel.VERBOSE -> Res.string.log_verbose
            LogLevel.DEBUG -> Res.string.log_debug
            LogLevel.INFO -> Res.string.log_info
            LogLevel.WARN -> Res.string.log_warn
            LogLevel.ERROR -> Res.string.log_error
        }

@Composable
private fun Filters(
    chosen: EventFilter,
    isKiosk: Boolean,
    onChoose: (EventFilter) -> Unit,
) = FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
    // Elsewhere there is room to touch around them already
    val place = if (isKiosk) Modifier.padding(bottom = 8.dp).heightIn(min = LocalMeasures.current.target) else Modifier
    for (filter in EventFilter.entries) {
        FilterChip(filter == chosen, { onChoose(filter) }, { Text(stringResource(filter.title)) }, place)
    }
}

private sealed interface EventRow {
    class Day(
        val date: String,
    ) : EventRow

    class Entry(
        val event: DiagnosticsEvent,
    ) : EventRow
}

/** A time without a day says nothing of what happened yesterday. */
private fun List<DiagnosticsEvent>.withDays(): List<EventRow> =
    groupBy { localDay(it.at) }.flatMap { (day, events) -> listOf(EventRow.Day(day)) + events.map(EventRow::Entry) }

@Composable
private fun EventLines(event: DiagnosticsEvent) =
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        Arrangement.spacedBy(12.dp),
    ) {
        val type = event.type
        ToneDot(type.tone, Modifier.padding(top = 5.dp))
        Column(Modifier.weight(1f)) {
            val title = type?.let { stringResource(it.title) } ?: stringResource(Res.string.event_other)
            Text(title, style = MaterialTheme.typography.titleSmall)
            event.detail?.let { Note(it) }
        }
        Note(exactTime(event.at).text())
    }

private const val THREE = 3
private val ONE_ROW = 600.dp
