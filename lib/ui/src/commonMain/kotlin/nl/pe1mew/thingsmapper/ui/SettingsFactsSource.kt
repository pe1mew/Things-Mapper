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
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PacketCue
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.map.MapSettings
import kotlin.time.Duration.Companion.seconds

/** Everything the user can set, and the switch that shows all of it. */
private val everything =
    SettingsPage.entries.flatMap { it.keys } + AppSettings.showAll + AppSettings.logLevel + MapSettings.view

internal fun SettingsStore.values(): SettingValues =
    SettingValues(everything.associateWith { observe(it).value }, everything.filter(::isFixed).toSet())

internal fun SettingsStore.changes(): Flow<SettingValues> = combine(everything.map { observe(it) }) { values() }

/** Where the pages of the settings get what is no setting. */
internal class SettingsFactsSource(
    private val app: Mapper,
    private val cache: MapCache,
    private val cue: PacketCue?,
) {
    private val server = MutableStateFlow<String?>(null)

    private val fixed: Flow<SettingsFacts> =
        flow {
            serverChanged()
            val first =
                SettingsFacts(
                    installation = app.installation.get().value,
                    version = app.app.version,
                    targets = app.uploads.status.keys,
                    sources = app.receivers.associate { it.id.value to it.label },
                    canApproximate = app.receivers.any { it.approximate != null },
                    canSound = cue != null,
                    canVibrate = cue?.canVibrate == true,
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
                if (isOpen) {
                    combine(offered(), app.positionStatus(), ::Pair)
                } else {
                    flowOf(emptyList<SourceOffer>() to null)
                }
            }
        return combine(fixed, source) { facts, (offers, position) -> facts.copy(offers = offers, position = position) }
    }

    /** Looks at the names of the ports only; that disturbs no receiver. */
    suspend fun offers(): List<SourceOffer> =
        withContext(Dispatchers.Default) {
            app.receivers.map { SourceOffer(it.id.value, it.label, it.ports(), it.approximate != null) }
        }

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

    private companion object {
        /** So that a receiver shows soon after it was plugged in. */
        val LOOK_AGAIN = 2.seconds
    }
}

/** What the chosen source brings, with an age that counts up. The receiver works for as long as somebody looks. */
internal fun Mapper.positionStatus(): Flow<PositionStatus> =
    channelFlow {
        launch { position.fixes.collect {} }
        while (true) {
            send(PositionStatus(position.state.value, position.now()))
            withTimeoutOrNull(1.seconds) {
                val seen = position.state.value
                position.state.first { it != seen }
            }
        }
    }

/** Where the user is or lives, and what they wrote themselves: that is nobody's business. */
private val personal: Set<SettingKey<*>> =
    with(ReceiverSettings) { setOf(latitude, longitude, altitude) } +
        setOf(MapSettings.view, MapSettings.own, MappingSettings.experimentName)

/** For a bug report: everything that is not at its default, without what is personal. */
internal fun SettingsStore.reportLines(): List<String> =
    everything.mapNotNull { key -> line(key)?.let { if (isFixed(key)) "$it (by the settings file)" else it } }

private fun <T> SettingsStore.line(key: SettingKey<T>): String? {
    val value = observe(key).value
    return when {
        value == key.default -> null
        key in personal -> "${key.name} is set"
        else -> "${key.name} = ${key.toText(value)}"
    }
}
