// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.SessionEvent
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.FollowMode
import nl.pe1mew.thingsmapper.map.MapLayers
import nl.pe1mew.thingsmapper.map.MapScene
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.OwnMapStore
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.TileLoader
import nl.pe1mew.thingsmapper.map.TileSource
import nl.pe1mew.thingsmapper.map.Viewport
import nl.pe1mew.thingsmapper.ui.resources.source
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What the map shows, besides what it shares with the drive view. */
@Immutable
internal data class MapScreenState(
    val map: MapState,
    val tiles: TileImages,
    val figures: SessionFigures = SessionFigures(),
    val baseMap: BaseMap = BaseMap.STANDARD,
    val layers: MapLayers = MapLayers(),
    val hasLegend: Boolean = true,
    /** The user has entered a map of their own. */
    val hasOwnMap: Boolean = false,
)

internal sealed interface MapEvent {
    data class Choose(
        val baseMap: BaseMap,
    ) : MapEvent

    /** One of the switches of the layers. */
    data class Switch(
        val layer: SettingKey<Boolean>,
    ) : MapEvent

    /** The base map in the colours of the theme. */
    data class Draw(
        val style: MapStyle,
    ) : MapEvent

    /** Whether somebody can see the map. */
    data class Look(
        val isShown: Boolean,
    ) : MapEvent
}

/**
 * The map with the session that runs, or the last one. It lives as long as the application has a window, not only
 * while the map shows, so that all points are there when the user comes back to it.
 */
internal class MapModel(
    private val app: Mapper,
    supply: TileSupply,
) : ScreenModel<MapScreenState, MapEvent>() {
    private val settings = app.settings
    private val tiles = loader(TileSource.OPEN_STREET_MAP, supply)
    private val own = OwnMapStore(settings, app.secrets).current.map { it?.let { map -> loader(map.source(), supply) } }
    private val shown = MutableStateFlow(firstMap() to SessionFigures())
    private val map get() = shown.value.first
    private val isSeen = MutableStateFlow(false)

    private val layers: Flow<MapLayers> =
        with(MapSettings) {
            combine(
                settings.observe(points),
                settings.observe(lines),
                settings.observe(gateways),
                settings.observe(track),
                ::MapLayers,
            )
        }

    override val state: StateFlow<MapScreenState> =
        combine(
            shown,
            settings.observe(MapSettings.baseMap),
            own,
            layers,
            settings.observe(MapSettings.legend),
        ) { (map, figures), chosen, own, layers, hasLegend ->
            // One that cannot be read any more leaves the usual map
            val baseMap = if (chosen == BaseMap.OWN && own == null) BaseMap.STANDARD else chosen
            val shown = own?.takeIf { baseMap == BaseMap.OWN } ?: tiles
            MapScreenState(map, shown, figures, baseMap, layers, hasLegend, own != null)
        }.asState(MapScreenState(map, tiles))

    init {
        viewModelScope.launch { layers.collect { map.layers = it } }
        viewModelScope.launch { settings.observe(MapSettings.turns).collect { map.following.turns = it } }
        viewModelScope.launch { followPosition() }
        viewModelScope.launch {
            app.sessions.state
                .map { it.session?.id }
                .filterNotNull()
                .distinctUntilChanged()
                .collectLatest { show(it) }
        }
        viewModelScope.launch { keepView() }
    }

    override fun on(event: MapEvent) {
        when (event) {
            is MapEvent.Choose -> viewModelScope.launch { settings.set(MapSettings.baseMap, event.baseMap) }
            is MapEvent.Switch -> viewModelScope.launch { switch(event.layer) }
            is MapEvent.Look -> isSeen.value = event.isShown
            is MapEvent.Draw -> (state.value.tiles as? TileLoader)?.style = event.style
        }
    }

    private fun loader(
        source: TileSource,
        supply: TileSupply,
    ) = TileLoader(source, supply.port, supply.store, app.clock)

    private suspend fun switch(layer: SettingKey<Boolean>) = settings.set(layer, !settings.observe(layer).value)

    /** Without a stored view it is one of the whole world, until there is a place to show. */
    private fun firstMap(): MapState {
        val stored = MapSettings.camera(settings.observe(MapSettings.view).value)
        return MapState(MapScene(), stored ?: WORLD, isNew = stored == null)
    }

    /** There is no own position where no node needs it: the receiver is off then (REQ-F-191). */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun followPosition() {
        // Nobody else may cause it to be asked for (FDS-4.1)
        val approximate = isSeen.flatMapLatest { if (it) app.approximate else flowOf(null) }
        combine(app.activeProfile, app.position.state, approximate, ::Triple).collect { (profile, position, about) ->
            val mode = profile.followMode()
            if (map.following.mode != mode) map.following.mode = mode
            map.position =
                when (position) {
                    is PositionState.Current -> position.fix
                    is PositionState.Stale -> position.fix
                    is PositionState.Searching -> about
                    is PositionState.NoSource -> null
                }
        }
    }

    /** First what is stored, then what comes; the next session begins another map. */
    private suspend fun show(session: SessionId) =
        coroutineScope {
            val drawn = SessionOnMap(MappingSettings.read(settings).position.freshnessWindow + A_LITTLE)
            val events = Channel<SessionEvent>(Channel.UNLIMITED)
            // Listens before the store is read, and never makes the pipeline wait
            launch(Dispatchers.Default, CoroutineStart.UNDISPATCHED) { app.sessions.events.collect(events::send) }
            shown.value = map.next(drawn.scene) to SessionFigures()
            drawn.travelled(
                app.stores.session.fixes
                    .between(session, EVER.start, EVER.endInclusive),
            )
            app.stores.session.measurements
                .measurements(session)
                .collect(drawn::add)
            refresh(drawn)
            for (event in events) {
                var next: SessionEvent? = event
                while (next != null) {
                    drawn.take(next, session)
                    next = events.tryReceive().getOrNull()
                }
                refresh(drawn)
            }
        }

    private fun SessionOnMap.take(
        event: SessionEvent,
        session: SessionId,
    ) {
        when (event) {
            is SessionEvent.Stored -> {
                if (event.measurement.sessionId == session) add(event.measurement)
            }

            is SessionEvent.Changed -> {
                if (event.measurement.sessionId == session) change(event.measurement)
            }

            is SessionEvent.Moved -> {
                if (event.session == session) travel(event.fix)
            }

            is SessionEvent.SendsPosition -> {}
        }
    }

    private fun refresh(drawn: SessionOnMap) {
        map.changed()
        shown.value = map to drawn.figures
    }

    /** Stores what the map shows a moment after it came to rest (REQ-F-067). */
    private suspend fun keepView() {
        var stored = map.camera
        shown.map { it.first }.distinctUntilChanged().collectLatest { map ->
            while (true) {
                snapshotFlow { map.camera }.first { !map.isNew && !map.isApproximate && !it.isLike(stored) }
                // While it follows, the next position centres it anyway: now and then will do, for the memory card
                withTimeoutOrNull(WHILE_FOLLOWING) {
                    snapshotFlow { map.camera }.first { !map.following.isOn || it.zoom != stored.zoom }
                }
                delay(MOMENT)
                stored = map.camera
                settings.set(MapSettings.view, MapSettings.viewText(stored))
            }
        }
    }

    private fun Camera.isLike(other: Camera) = x == other.x && y == other.y && zoom == other.zoom

    private companion object {
        val WORLD = Camera.at(lat = 25.0, lon = 0.0, zoom = 2.0, Viewport(1, 1))
        val WHILE_FOLLOWING = 5.minutes
        val MOMENT = 2.seconds

        /** The next fix comes a little after the last one has expired. */
        val A_LITTLE = 5.seconds
        val EVER = EpochNanos(Long.MIN_VALUE)..EpochNanos(Long.MAX_VALUE)
    }
}

/** What the map follows in a session with this profile (FDS-8.4). */
internal fun Profile?.followMode(): FollowMode =
    when {
        this == null || usesAppPosition -> FollowMode.POSITION
        deviceIds.size == 1 -> FollowMode.NEWEST_POINT
        else -> FollowMode.NEWEST_POINT_OUTSIDE
    }
