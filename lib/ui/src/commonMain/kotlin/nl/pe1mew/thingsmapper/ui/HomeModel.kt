// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.LastPacket
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.SessionError
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.with
import nl.pe1mew.thingsmapper.map.MapSettings
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class HomeModel(
    private val app: Mapper,
    report: StartReport,
    isKiosk: Boolean,
) : ScreenModel<HomeState, HomeEvent>() {
    private val queue = MutableStateFlow(BannerQueue())
    private val refused = MutableStateFlow<StartProblem?>(null)

    // The kiosk goes on with a new session by itself (FDS-2.4)
    private val atStart =
        report.notices.map { it.banner() } + listOfNotNull(interruptedBanner(report.recovery).takeUnless { isKiosk })

    private val moment = MutableStateFlow(Moment())
    private val closedSummary = MutableStateFlow<SessionId?>(null)

    override val state: StateFlow<HomeState> =
        combine(session(), surroundings(), refused, moment, seconds()) { session, around, refused, moment, _ ->
            homeState(session, around, refused).let { (home, banners) ->
                val isReady = moment.isIntroduced && home.canStart
                home.copy(isReady = isReady) to
                    banners + listOfNotNull(noNotificationsBanner().takeIf { moment.isUnseen })
            }
        }.onEach { (_, banners) -> queue.update { it.with(banners) } }
            .combine(queue) { (state, _), queue -> state.copy(banners = queue) }
            .distinctUntilChanged()
            .asState(HomeState())

    init {
        viewModelScope.launch {
            app.sessions.state
                .map { it.session?.id }
                .filterNotNull()
                .distinctUntilChanged()
                .collect {
                    queue.update(BannerQueue::sessionStarted)
                    introduced(false)
                }
        }
    }

    override fun on(event: HomeEvent) {
        viewModelScope.launch {
            when (event) {
                HomeEvent.Start -> {
                    refused.value = app.start()
                }

                HomeEvent.Stop -> {
                    app.sessions.stop()
                }

                HomeEvent.ShowPoints -> {
                    app.settings.set(MapSettings.points, true)
                }

                is HomeEvent.Close -> {
                    close(event.banner)
                }

                is HomeEvent.RetryNow -> {
                    retry(event.target)
                }

                is HomeEvent.UndoMode -> {
                    app.hints.undo(event.hint)
                }

                HomeEvent.UploadAgain -> {
                    state.value.ended?.let { app.choices.uploadAgain(it.summary.session) }
                }

                HomeEvent.CloseSummary -> {
                    closedSummary.value = state.value.ended?.run { summary.session.id }
                }

                is HomeEvent.Introduced -> {
                    introduced(event.isIt)
                }

                HomeEvent.HasNoNotifications -> {
                    moment.update { it.copy(isUnseen = true) }
                }

                // The frame around the screens leads there
                is HomeEvent.Leads -> {}
            }
        }
    }

    private fun introduced(isIt: Boolean) = moment.update { it.copy(isIntroduced = isIt) }

    private suspend fun retry(target: TargetId) {
        val session = app.sessions.state.value.session
        // Without a session only what an interruption has left can wait
        if (session == null) app.uploads.retryNow(target) else app.choices.retryNow(target, session.id)
    }

    private suspend fun close(banner: BannerKey) {
        queue.update { it.without(banner) }
        when (banner.kind) {
            BannerKind.SESSION_ENDED -> {
                app.sessions.close()
            }

            BannerKind.NO_NOTIFICATIONS -> {
                moment.update { it.copy(isUnseen = false) }
            }

            BannerKind.PLAIN_SECRETS -> {
                app.settings.set(AppSettings.knowsPlainSecrets, true)
            }

            else -> {}
        }
    }

    /** With the banners whose cause is there now. */
    private fun homeState(
        run: RunView,
        around: Surroundings,
        refused: StartProblem?,
    ): Pair<HomeState, List<Banner>> {
        val now = app.position.now()
        val last = run.last?.takeIf { it.measurement.sessionId == run.state.session?.id }
        val hasFailed = ((run.state as? SessionState.Error)?.error) is SessionError.Link
        val link = linkIndicator(around.profile, run.links, hasFailed)
        val position =
            around.position?.let { positionIndicator(it, now, app.settings.accuracyWarning()) }
                ?: nodePositionIndicator(last?.measurement?.nodePosition())
        val packet = packetIndicator(last?.measurement, last?.let(app::ageOf) ?: Duration.ZERO)
        val upload = uploadIndicator(around.uploads, run.rejected, app.clock.now())
        val home =
            HomeState(
                indicators = listOf(link, position, packet, upload),
                control = run.state.control,
                session = sessionLine(run.state, link.tone, app.clock.now()),
                missing = missing(run.state, around.profile, refused),
                live = liveView(run, around, last),
                profile = around.profile,
                version = "Things Mapper ${app.app.version}",
                ended = around.notices.ended,
            )
        return home to banners(run, around)
    }

    private fun banners(
        run: RunView,
        around: Surroundings,
    ): List<Banner> {
        val remedies = Remedies(around.profile, isPhone = app.app.platform in phones)
        val single = listOfNotNull(endedBanner(run.state, remedies), hiddenPointsBanner().takeIf { around.hidesPoints })
        val problem = (around.position as? PositionState.NoSource)?.problem
        val isLocationOff = problem == SourceProblem.NO_PERMISSION || problem == SourceProblem.SWITCHED_OFF
        return single + around.notices.alerts.banners(remedies, isLocationOff, app.alerts::lasting) +
            around.uploads.values.mapNotNull { it.banner() } + around.notices.hints.map { it.banner() } + atStart
    }

    private fun liveView(
        run: RunView,
        around: Surroundings,
        last: LastPacket?,
    ): LiveView {
        val fix = around.position?.fix
        return LiveView(
            last = last?.measurement,
            age = last?.let(app::ageOf) ?: Duration.ZERO,
            fix = fix,
            fixAge = fix?.let { app.position.now() - it.time } ?: Duration.ZERO,
            running = run.state.session?.let { (run.endedAt ?: app.clock.now()) - it.startedAt },
            summary = run.summary,
        )
    }

    private fun session(): Flow<RunView> =
        combine(app.sessions.state, app.sessions.links, app.last, summary()) { state, links, last, summary ->
            // The links tell of the last session until the next one starts
            RunView(state, if (state is SessionState.Idle) emptyList() else links.values, last, summary)
        }

    private fun surroundings(): Flow<Surroundings> =
        combine(
            app.activeProfile,
            app.position(),
            app.uploadStatus(),
            app.settings.observe(MapSettings.points),
            combine(app.alerts.state, app.hints.hints, app.endedSession(closedSummary), ::Notices),
        ) { profile, position, uploads, showsPoints, notices ->
            Surroundings(profile, position, uploads, !showsPoints, notices)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun summary(): Flow<SessionSummary?> =
        app.sessions.state
            .map { it.session?.id }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id == null) {
                    flowOf(null)
                } else {
                    app.stores.session.sessions
                        .summary(id)
                }
            }

    private companion object {
        /** The ages count up. */
        fun seconds() =
            flow {
                while (true) {
                    emit(Unit)
                    delay(1.seconds)
                }
            }
    }
}

/** What the user has done just now. */
private data class Moment(
    /** Refused the notifications. */
    val isUnseen: Boolean = false,
    /** Gone through the steps of the first start. */
    val isIntroduced: Boolean = false,
)

private val HomeState.canStart get() = control == Control.START && missing == null && ended == null

/** Null while the nodes send positions of their own. Without a session the receiver works for the map. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun Mapper.position(): Flow<PositionState?> =
    activeProfile
        .map { it?.usesAppPosition ?: true }
        .distinctUntilChanged()
        .flatMapLatest { isUsed ->
            if (isUsed) {
                channelFlow<PositionState?> {
                    launch { position.fixes.collect {} }
                    position.state.collect { send(it) }
                }
            } else {
                flowOf(null)
            }
        }

/** Of every target of this build. */
internal fun Mapper.uploadStatus(): Flow<Map<TargetId, UploadStatus>> {
    val each = uploads.status.values
    return if (each.isEmpty()) flowOf(emptyMap()) else combine(each) { all -> all.associateBy { it.state.target } }
}
