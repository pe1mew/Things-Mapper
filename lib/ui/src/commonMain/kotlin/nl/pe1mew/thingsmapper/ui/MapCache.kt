// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.TileStore

/** The tiles on the disk, for the settings: how much room they take and how much they may take (TDS-7.2). */
internal class MapCache(
    private val settings: SettingsStore,
    private val store: TileStore,
    scope: CoroutineScope,
) {
    private val usual = store.maxBytes
    private val mutableBytes = MutableStateFlow<Long?>(null)

    /** Null until [count] was asked for. */
    val bytes: StateFlow<Long?> = mutableBytes.asStateFlow()
    val usualMb: Int = (usual / MB).toInt()

    init {
        scope.launch(Dispatchers.Default) {
            var isFirst = true
            settings.observe(MapSettings.cacheSize).collect { size ->
                store.maxBytes = if (size > 0) size * MB else usual
                // At the start that would mean a look at every tile
                if (!isFirst) {
                    store.trim()
                    count()
                }
                isFirst = false
            }
        }
    }

    suspend fun count() = withContext(Dispatchers.Default) { mutableBytes.value = store.bytes() }

    suspend fun clear() {
        withContext(Dispatchers.Default) { store.clear() }
        count()
    }

    private companion object {
        const val MB = 1_000_000L
    }
}
