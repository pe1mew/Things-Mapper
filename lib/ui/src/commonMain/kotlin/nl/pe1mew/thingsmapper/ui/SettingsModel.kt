// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.CueSettings
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.EndpointProblem
import nl.pe1mew.thingsmapper.core.FixedPosition
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PacketCue
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadChange
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.OwnMap
import nl.pe1mew.thingsmapper.map.OwnMapProblem
import nl.pe1mew.thingsmapper.map.OwnMapStore
import nl.pe1mew.thingsmapper.map.TileStore
import nl.pe1mew.thingsmapper.ui.SettingsQuestion.Kind

/** SCR-09: every setting, page by page. A switch or a choice works at once; what is typed is saved together. */
internal class SettingsModel(
    private val app: Mapper,
    tiles: TileStore,
    private val cue: PacketCue? = null,
) : ScreenModel<SettingsState, SettingsEvent>() {
    private val settings = app.settings
    private val cache = MapCache(settings, tiles, viewModelScope)
    private val ownMap = OwnMapStore(settings, app.secrets)
    private val facts = SettingsFactsSource(app, cache, cue)
    private val open = MutableStateFlow<Pair<SettingsPage, PageForm?>>(SettingsPage.OVERVIEW to null)
    private val question = MutableStateFlow<SettingsQuestion?>(null)
    private var typing: Job? = null
    private val now get() = settings.values()

    override val state: StateFlow<SettingsState> =
        combine(
            open,
            settings.changes(),
            facts.of(open.map { it.first }),
            question,
        ) { (page, form), values, facts, asked -> SettingsState(page, values, facts, form, asked) }
            .asState(SettingsState(values = now))

    override fun on(event: SettingsEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.Open -> open(event.page)
                SettingsEvent.Back -> back()
                is SettingsEvent.Change<*> -> change(event)
                is SettingsEvent.Upload -> upload(event.change)
                is SettingsEvent.ChooseSource -> choose(event.id)
                SettingsEvent.Save -> save()
                SettingsEvent.ClearTiles -> ask(Kind.CLEAR_TILES) { cache.clear() }
                SettingsEvent.Confirm -> question.getAndUpdate { null }?.onConfirm?.invoke()
                SettingsEvent.Cancel -> question.value = null
            }
        }
    }

    private suspend fun <T> change(event: SettingsEvent.Change<T>) {
        settings.set(event.key, event.value)
        // So that the user knows what to listen for
        if (event.value == true && event.key == CueSettings.sound) cue?.sound()
        if (event.value == true && event.key == CueSettings.vibration) cue?.vibrate()
    }

    private fun ask(
        kind: Kind,
        count: Int = 0,
        action: suspend () -> Unit,
    ) {
        question.value = SettingsQuestion(kind, count, action)
    }

    private suspend fun open(page: SettingsPage) {
        val form =
            when (page) {
                SettingsPage.MAPPING -> MappingForm(now)
                SettingsPage.MY_SERVER -> ServerForm(app.endpoint.input(), now[UploadSettings.customFormat])
                SettingsPage.OWN_MAP -> OwnMapForm(ownMap.current.first())
                else -> null
            }
        typing?.cancel()
        typing =
            (form as? MappingForm)?.let {
                viewModelScope.launch {
                    snapshotFlow {
                        it.experiment.text
                            .toString()
                            .trim()
                    }.drop(1).collect { name ->
                        settings.set(MappingSettings.experimentName, name)
                    }
                }
            }
        if (page == SettingsPage.MAP) cache.count()
        open.value = page to form
    }

    private suspend fun back() {
        val (page, form) = open.value
        if (form?.isChanged == true) ask(Kind.DISCARD) { open(page.parent) } else open(page.parent)
    }

    private suspend fun upload(change: UploadChange) {
        val count = app.choices.givesUp(change)
        when {
            change == UploadChange.SendFailing(isOn = true) -> ask(Kind.SEND_FAILING) { app.choices.make(change) }
            count > 0 -> ask(Kind.SWITCH_OFF, count) { app.choices.make(change) }
            else -> app.choices.make(change)
        }
    }

    private suspend fun choose(source: String) {
        val form = open.value.second as? MappingForm
        form?.isPlacing = source == ReceiverSettings.MANUAL
        if (source == ReceiverSettings.MANUAL) {
            // Until the user has said where that is, the source stays as it was
            if (form?.place != null && !form.isChanged) settings.set(ReceiverSettings.source, source)
            return
        }
        if (now[ReceiverSettings.port].isEmpty()) {
            val only =
                facts
                    .offers()
                    .find { it.id == source }
                    ?.ports
                    ?.singleOrNull()
            only?.let { settings.set(ReceiverSettings.port, it) }
        }
        settings.set(ReceiverSettings.source, source)
    }

    private suspend fun save() {
        when (val form = open.value.second) {
            is MappingForm -> {
                form.place?.let { settings.fix(it) }?.also { open(SettingsPage.MAPPING) }
            }

            is ServerForm -> {
                save(form, form.input)
            }

            is OwnMapForm -> {
                save(form.map)
            }

            null -> {}
        }
    }

    private suspend fun save(
        form: ServerForm,
        input: EndpointInput,
        mayGiveUp: Boolean = false,
    ) {
        if (EndpointProblem.NOT_ENCRYPTED in input.problems()) {
            ask(Kind.NOT_ENCRYPTED) { save(form, input.copy(insecureAcknowledged = true)) }
            return
        }
        val change = UploadChange.Format(form.format).takeIf { it.format != now[UploadSettings.customFormat] }
        val count = change?.let { app.choices.givesUp(it) } ?: 0
        if (count > 0 && !mayGiveUp) {
            ask(Kind.CHANGE_FORMAT, count) { save(form, input, mayGiveUp = true) }
            return
        }
        app.endpoint.save(input)
        change?.let { app.choices.make(it) }
        app.uploads.retryNow(TargetId.CUSTOM)
        facts.serverChanged()
        open(SettingsPage.MY_SERVER)
    }

    /** Whoever enters a map wants to see it. */
    private suspend fun save(map: OwnMap) {
        if (OwnMapProblem.NOT_ENCRYPTED in map.problems()) {
            ask(Kind.NOT_ENCRYPTED) { save(map.copy(acceptsHttp = true)) }
            return
        }
        ownMap.save(map)
        settings.set(MapSettings.baseMap, BaseMap.OWN)
        open(SettingsPage.MAP)
    }
}

private suspend fun SettingsStore.fix(place: FixedPosition) =
    with(ReceiverSettings) {
        set(latitude, place.lat)
        set(longitude, place.lon)
        set(altitude, place.alt)
        set(source, MANUAL)
    }
