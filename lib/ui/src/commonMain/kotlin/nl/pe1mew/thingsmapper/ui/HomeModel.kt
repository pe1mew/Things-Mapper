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
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadStatus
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

    private val hidden = hiddenPointsBanner { on(HomeEvent.ShowPoints) }

    override val state: StateFlow<HomeState> =
        combine(session(), surroundings(), refused, seconds()) { session, surroundings, refused, _ ->
            homeState(session, surroundings, refused)
        }.onEach { (_, banners) -> queue.update { it.with(banners) } }
            .combine(queue) { (state, _), queue -> state.copy(banners = queue) }
            .distinctUntilChanged()
            .asState(HomeState())

    override fun on(event: HomeEvent) {
        viewModelScope.launch {
            when (event) {
                HomeEvent.Start -> refused.value = app.start()
                HomeEvent.Stop -> app.sessions.stop()
                HomeEvent.ShowPoints -> app.settings.set(MapSettings.points, true)
                is HomeEvent.Close -> close(event.banner)
            }
        }
    }

    private suspend fun close(banner: BannerKey) {
        queue.update { it.without(banner) }
        when (banner.kind) {
            BannerKind.SESSION_ENDED -> {
                app.sessions.close()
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
            )
        return home to listOfNotNull(endedBanner(run.state), hidden.takeIf { around.hidesPoints }) + atStart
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
            position(),
            uploads(),
            app.settings.observe(MapSettings.points),
        ) { profile, position, uploads, showsPoints -> Surroundings(profile, position, uploads, !showsPoints) }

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

    /** Null while the nodes send positions of their own. Without a session the receiver works for the map. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun position(): Flow<PositionState?> =
        app.activeProfile
            .map { it?.usesAppPosition ?: true }
            .distinctUntilChanged()
            .flatMapLatest { isUsed ->
                if (isUsed) {
                    channelFlow<PositionState?> {
                        launch { app.position.fixes.collect {} }
                        app.position.state.collect { send(it) }
                    }
                } else {
                    flowOf(null)
                }
            }

    private fun uploads(): Flow<Map<TargetId, UploadStatus>> {
        val each = app.uploads.status.values
        return if (each.isEmpty()) flowOf(emptyMap()) else combine(each) { all -> all.associateBy { it.state.target } }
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
