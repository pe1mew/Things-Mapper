// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.map.MapSettings
import kotlin.time.Duration.Companion.seconds

/** Everything the user can set, and the switch that shows all of it. */
private val everything = SettingsPage.entries.flatMap { it.keys } + AppSettings.showAll + MapSettings.view

internal fun SettingsStore.values(): SettingValues =
    SettingValues(everything.associateWith { observe(it).value }, everything.filter(::isFixed).toSet())

internal fun SettingsStore.changes(): Flow<SettingValues> = combine(everything.map { observe(it) }) { values() }

/** Where the pages of the settings get what is no setting. */
internal class SettingsFactsSource(
    private val app: Mapper,
    private val cache: MapCache,
) {
    private val server = MutableStateFlow<String?>(null)

    private val fixed: Flow<SettingsFacts> =
        flow {
            serverChanged()
            val first =
                SettingsFacts(
                    installation = app.installation.get().value,
                    targets = app.uploads.status.keys,
                    isServerFixed = app.endpoint.isFixed,
                    usualCache = cache.usualMb,
                )
            emitAll(
                combine(app.activeProfile, server, cache.bytes) { profile, server, bytes ->
                    first.copy(profile = profile?.name, server = server, tiles = bytes)
                },
            )
        }

    /** Without the page of the source neither the ports are looked at nor the receiver is needed (REQ-F-191). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun of(page: Flow<SettingsPage>): Flow<SettingsFacts> {
        val source =
            page.map { it == SettingsPage.MAPPING }.distinctUntilChanged().flatMapLatest { isOpen ->
                if (isOpen) combine(offered(), position(), ::Pair) else flowOf(emptyList<SourceOffer>() to null)
            }
        return combine(fixed, source) { facts, (offers, position) -> facts.copy(offers = offers, position = position) }
    }

    /** Looks at the names of the ports only; that disturbs no receiver. */
    suspend fun offers(): List<SourceOffer> =
        withContext(Dispatchers.Default) { app.receivers.map { SourceOffer(it.id.value, it.label, it.ports()) } }

    suspend fun serverChanged() {
        val address =
            app.endpoint
                .input()
                .url
                .reveal()
        server.value = address.substringAfter("://", "").takeWhile { it !in "/?#" }.ifEmpty { null }
    }

    private fun offered() =
        flow {
            while (true) {
                emit(offers())
                delay(LOOK_AGAIN)
            }
        }.distinctUntilChanged()

    private fun position(): Flow<PositionStatus> =
        channelFlow {
            launch { app.position.fixes.collect {} }
            while (true) {
                send(PositionStatus(app.position.state.value, app.position.now()))
                withTimeoutOrNull(1.seconds) {
                    val seen = app.position.state.value
                    app.position.state.first { it != seen }
                }
            }
        }

    private companion object {
        /** So that a receiver shows soon after it was plugged in. */
        val LOOK_AGAIN = 2.seconds
    }
}
