// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import nl.pe1mew.thingsmapper.core.SettingsStore

/** A map of the user's own choice, whose terms the user has accepted (FDS-8.2, REQ-F-069). */
public data class OwnMap(
    /** With `{z}`, `{x}` and `{y}`, and `{s}` when there are [subdomains]; a secret, as many hold a key. */
    val address: Secret,
    /** Whose map it is, in the words that its owner asks for. */
    val attribution: String,
    val zooms: IntRange = 0..USUAL_MAX_ZOOM,
    val subdomains: List<String> = emptyList(),
    /** The user accepts a connection without encryption. */
    val acceptsHttp: Boolean = false,
) {
    /** What is wrong with it; empty when the map can show it. */
    public fun problems(): Set<OwnMapProblem> =
        buildSet {
            val text = address.reveal()
            val hasParts = listOf("{s}", "{z}", "{x}", "{y}").fold(text) { rest, part -> rest.replace(part, "0") }
            when {
                !form.matches(hasParts) -> add(OwnMapProblem.ADDRESS)
                listOf("{z}", "{x}", "{y}").any { it !in text } -> add(OwnMapProblem.PLACES)
                !acceptsHttp && !text.startsWith("https://") -> add(OwnMapProblem.NOT_ENCRYPTED)
            }
            val names = subdomains.all { name.matches(it) }
            if (!names || ("{s}" in text && subdomains.isEmpty())) add(OwnMapProblem.SUBDOMAINS)
            if (attribution.isBlank()) add(OwnMapProblem.ATTRIBUTION)
            if (zooms.isEmpty() || zooms.first < 0 || zooms.last > Camera.MAX_ZOOM) add(OwnMapProblem.ZOOMS)
        }

    public fun source(): TileSource =
        TileSource(address.reveal(), Attribution(attribution), zooms, subdomains, acceptsHttp)

    public companion object {
        public const val USUAL_MAX_ZOOM: Int = 19
        private val form = Regex("https?://([^/?#@\\s:]+|\\[[0-9a-fA-F:.]+])(:\\d{1,5})?/\\S*")
        private val name = Regex("[a-zA-Z0-9-]+")
    }
}

public enum class OwnMapProblem {
    /** No `http` or `https` address of a server and something on it. */
    ADDRESS,

    /** Without `{z}`, `{x}` and `{y}` every tile would be the same. */
    PLACES,
    NOT_ENCRYPTED,

    /** None for the `{s}` in the address, or one that is no name. */
    SUBDOMAINS,
    ATTRIBUTION,
    ZOOMS,
}

/** Keeps the user's own map: its address with the secrets, the rest in one setting, so that it is never half new. */
public class OwnMapStore(
    private val settings: SettingsStore,
    private val secrets: SecretStore,
) {
    /** Null while there is none, or while its address cannot be read. */
    public val current: Flow<OwnMap?> = settings.observe(MapSettings.own).map(::read)

    private suspend fun read(text: String): OwnMap? {
        val parts = text.split('\n')
        if (parts.size != PARTS) return null
        val levels = parts[ZOOMS].split('-').mapNotNull { it.toIntOrNull() }
        val map =
            OwnMap(
                address = secrets.get(address) ?: Secret(""),
                attribution = parts[ATTRIBUTION],
                zooms = if (levels.size == 2) levels.first()..levels.last() else IntRange.EMPTY,
                subdomains = parts[SUBDOMAINS].split(',').filter { it.isNotEmpty() },
                acceptsHttp = parts[HTTP].toBoolean(),
            )
        return map.takeIf { it.problems().isEmpty() }
    }

    /** Stores a [map] without problems. */
    public suspend fun save(map: OwnMap) {
        val problems = map.problems()
        require(problems.isEmpty()) { "The map has problems: $problems" }
        // First the address: who sees the setting change reads it
        secrets.put(address, map.address)
        val zooms = "${map.zooms.first}-${map.zooms.last}"
        val subdomains = map.subdomains.joinToString(",")
        val attribution = map.attribution.replace(breaks, " ").trim()
        val text = listOf(map.source().id, zooms, "${map.acceptsHttp}", subdomains, attribution).joinToString("\n")
        settings.set(MapSettings.own, text)
    }

    private companion object {
        val address = SecretRef("map.own.address")
        val breaks = Regex("\\s+")

        /** The parts of the setting, after one that changes with the address. */
        const val ZOOMS = 1
        const val HTTP = 2
        const val SUBDOMAINS = 3
        const val ATTRIBUTION = 4
        const val PARTS = 5
    }
}
