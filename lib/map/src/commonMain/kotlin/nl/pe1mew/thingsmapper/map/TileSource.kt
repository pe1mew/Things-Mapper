// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

private const val FNV_START = -3750763034362895579L
private const val FNV_PRIME = 1099511628211L
private const val HEX = 16
private const val DEFAULT_MAX_ZOOM = 19

/**
 * A server of map tiles (FDS-8.2). The template holds `{z}`, `{x}` and `{y}`, and `{s}` when there are [subdomains].
 * It starts with `https://`; `http://` only when the user accepted that ([acceptsHttp]).
 */
public class TileSource(
    private val urlTemplate: String,
    public val attribution: Attribution,
    public val zooms: IntRange = 0..DEFAULT_MAX_ZOOM,
    private val subdomains: List<String> = emptyList(),
    acceptsHttp: Boolean = false,
) {
    init {
        require(urlTemplate.startsWith("https://") || (acceptsHttp && urlTemplate.startsWith("http://"))) {
            "a tile server needs https"
        }
        require(listOf("{z}", "{x}", "{y}").all { it in urlTemplate }) { "the address needs {z}, {x} and {y}" }
        require("{s}" !in urlTemplate || subdomains.isNotEmpty()) { "the address needs subdomains for {s}" }
        require(!zooms.isEmpty() && zooms.first >= 0 && zooms.last <= Camera.MAX_ZOOM) { "impossible zoom levels" }
    }

    /** The same for the same address, so that several ways to draw its tiles share them; a safe name for a folder. */
    internal val id: String =
        urlTemplate
            .encodeToByteArray()
            .fold(FNV_START) { hash, byte -> (hash xor (byte.toLong() and 0xFF)) * FNV_PRIME }
            .toULong()
            .toString(HEX)

    internal fun url(tile: TileId): String {
        val url = urlTemplate.replace("{z}", "${tile.z}").replace("{x}", "${tile.x}").replace("{y}", "${tile.y}")
        return if (subdomains.isEmpty()) url else url.replace("{s}", subdomains[(tile.x + tile.y) % subdomains.size])
    }

    public companion object {
        /** Under the tile usage policy of the OpenStreetMap Foundation. */
        public val OPEN_STREET_MAP: TileSource =
            TileSource(
                "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
                Attribution("© OpenStreetMap contributors", "https://www.openstreetmap.org/copyright"),
            )
    }
}
