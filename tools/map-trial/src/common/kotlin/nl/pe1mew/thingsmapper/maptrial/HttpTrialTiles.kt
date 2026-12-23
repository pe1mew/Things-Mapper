// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.map.Attribution
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.TileLoader
import nl.pe1mew.thingsmapper.map.TileSource
import nl.pe1mew.thingsmapper.map.TileStore
import nl.pe1mew.thingsmapper.net.HttpTiles

private const val STORE_BYTES = 200_000_000L
private const val NANOS_PER_MILLI = 1_000_000L

private object SystemClock : Clock {
    override fun now() = EpochNanos(System.currentTimeMillis() * NANOS_PER_MILLI)

    override fun monotonicNanos() = System.nanoTime()
}

/** Tiles as the app gets them, from `tile-server.py` on [port] of this device: no trial loads a public server. */
fun httpTiles(
    port: Int,
    folder: String,
    style: MapStyle = MapStyle.STANDARD,
): TileImages {
    val source = TileSource("http://127.0.0.1:$port/{z}/{x}/{y}.png", Attribution("Map trial"), acceptsHttp = true)
    val agent = "ThingsMapper/map-trial (+https://github.com/pe1mew/Things-Mapper)"
    return TileLoader(source, HttpTiles(agent), TileStore(folder, STORE_BYTES), SystemClock).also { it.style = style }
}
