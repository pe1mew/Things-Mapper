// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Counters
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventKind
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.Rfc3339
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.core.bugReport
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.filter_all
import nl.pe1mew.thingsmapper.ui.resources.filter_messages
import nl.pe1mew.thingsmapper.ui.resources.indicator_link
import nl.pe1mew.thingsmapper.ui.resources.indicator_position
import nl.pe1mew.thingsmapper.ui.resources.indicator_upload
import org.jetbrains.compose.resources.StringResource

/** What the list of events shows (04 GUI design, SCR-10); null stands for everything. */
internal enum class EventFilter(
    val title: StringResource,
    private val kinds: Set<EventKind>? = null,
) {
    ALL(Res.string.filter_all),
    LINK(Res.string.indicator_link, setOf(EventKind.LINK)),
    POSITION(Res.string.indicator_position, setOf(EventKind.POSITION)),
    UPLOAD(Res.string.indicator_upload, setOf(EventKind.UPLOAD)),
    MESSAGES(Res.string.filter_messages, setOf(EventKind.PARSE_ERROR, EventKind.QUEUE)),
    ;

    fun shows(event: DiagnosticsEvent): Boolean = kinds == null || event.kind in kinds
}

/** What became of the measurements that were meant for one target. */
@Immutable
internal data class TargetCounts(
    val status: UploadStatus,
    val uploads: Map<OutboxState, Long> = emptyMap(),
    val withheld: Map<WithheldReason, Long> = emptyMap(),
)

/** Before a bug report is saved. */
@Immutable
internal data class ReportStep(
    val withMessages: Boolean = false,
    val ways: FileWays = FileWays(),
)

@Immutable
internal data class DiagnosticsState(
    /** Null until a session has run since the app was started. */
    val counters: Counters? = null,
    val isMapping: Boolean = false,
    val targets: List<TargetCounts> = emptyList(),
    val position: PositionStatus? = null,
    /** Newest first; null until they are read. */
    val events: List<DiagnosticsEvent>? = null,
    val filter: EventFilter = EventFilter.ALL,
    val report: ReportStep? = null,
    /** There is a place to save a report. */
    val hasFiles: Boolean = false,
    val logs: String? = null,
)

internal sealed interface DiagnosticsAction {
    data class Show(
        val filter: EventFilter,
    ) : DiagnosticsAction

    data object OpenReport : DiagnosticsAction

    data class IncludeMessages(
        val isOn: Boolean,
    ) : DiagnosticsAction

    data class WriteReport(
        val way: FileWay,
    ) : DiagnosticsAction

    data object CloseReport : DiagnosticsAction
}

/** SCR-10: what happened, and the bug report (FDS-13). */
internal class DiagnosticsModel(
    private val app: Mapper,
    private val files: UserFiles?,
    logs: String?,
) : ScreenModel<DiagnosticsState, DiagnosticsAction>() {
    private val filter = MutableStateFlow(EventFilter.ALL)
    private val report = MutableStateFlow<ReportStep?>(null)

    /** The newest since the start of the app: the counters are of this one. */
    private val newest = MutableStateFlow<SessionId?>(null)
    private val first = DiagnosticsState(hasFiles = files != null, logs = logs)

    override val state: StateFlow<DiagnosticsState> =
        combine(session(), app.positionStatus(), events(), report) { session, position, (events, filter), report ->
            session.copy(position = position, events = events, filter = filter, report = report)
        }.asState(first)

    init {
        viewModelScope.launch {
            app.sessions.state
                .mapNotNull { it.session?.id }
                .collect { newest.value = it }
        }
    }

    override fun on(event: DiagnosticsAction) {
        when (event) {
            is DiagnosticsAction.Show -> {
                filter.value = event.filter
            }

            DiagnosticsAction.OpenReport -> {
                report.value =
                    files?.let { ReportStep(ways = FileWays(it.sharing != null)) }
            }

            is DiagnosticsAction.IncludeMessages -> {
                report.update { it?.copy(withMessages = event.isOn) }
            }

            is DiagnosticsAction.WriteReport -> {
                report.value?.let { viewModelScope.launch { write(it, event.way) } }
            }

            DiagnosticsAction.CloseReport -> {
                report.value = null
            }
        }
    }

    private suspend fun write(
        step: ReportStep,
        way: FileWay,
    ) {
        val text = app.bugReport(app.settings.reportLines(), step.withMessages)
        val name = reportName(app.clock.now())
        val result =
            when (way) {
                FileWay.SAVE -> files?.savePacked(name, text)
                FileWay.SHARE -> files?.sharing?.sharePacked(name, text)?.let(::resultOf)
            } ?: return
        val next =
            when (result) {
                SaveResult.SAVED -> null
                SaveResult.CANCELLED -> step
                SaveResult.FAILED -> step.copy(ways = step.ways.copy(failed = way))
            }
        // The user may have closed the sheet in the meantime
        report.compareAndSet(step, next)
    }

    private fun session(): Flow<DiagnosticsState> =
        combine(newest, app.sessions.state, app.diagnostics.counters, app.uploadStatus(), summary()) {
            newest,
            state,
            counters,
            uploads,
            summary,
            ->
            first.copy(
                counters = counters.takeIf { newest != null },
                isMapping = state.control != Control.START,
                targets =
                    uploads.map { (target, status) ->
                        val sent = summary?.uploads.orEmpty()[target].orEmpty()
                        TargetCounts(status, sent, counters.withheld[target].orEmpty())
                    },
            )
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun summary(): Flow<SessionSummary?> =
        newest.flatMapLatest { id ->
            id?.let {
                app.stores.session.sessions
                    .summary(it)
            } ?: flowOf(null)
        }

    private fun events() =
        combine(app.stores.events.events(), filter) { events, filter ->
            events.asReversed().filter(filter::shows) to filter
        }
}

/** Such as `thingsmapper-report-20261220T110441Z.zip` (FDS-7.1). */
internal fun reportName(now: EpochNanos): String {
    val time =
        Rfc3339
            .format(now)
            .substringBefore('.')
            .filter { it.isLetterOrDigit() }
            .removeSuffix("Z")
    return "thingsmapper-report-${time}Z.zip"
}
