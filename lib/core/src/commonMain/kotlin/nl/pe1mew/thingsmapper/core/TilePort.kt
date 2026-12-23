// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration

/** What the server of a map tile gave to ask later whether there is a newer one. */
public data class TileValidators(
    val etag: String? = null,
    val lastModified: String? = null,
)

/** The answer to the request for a map tile. */
public sealed interface TileAnswer {
    /** [freshFor] is null when the server does not say how long the tile may be used without asking again. */
    public class Tile(
        public val bytes: ByteArray,
        public val validators: TileValidators,
        public val freshFor: Duration?,
        /** False when the server forbids to keep it. */
        public val mayStore: Boolean = true,
    ) : TileAnswer

    /** The tile that belongs to the validators is still the latest. */
    public data class NotModified(
        val freshFor: Duration?,
    ) : TileAnswer

    public data class Refused(
        val status: Int,
        val retryAfter: Duration? = null,
    ) : TileAnswer

    /** Timeout, no connection, or an answer that cannot be a tile. */
    public data class NoAnswer(
        val error: String,
    ) : TileAnswer
}

/** Gets the tiles of the base map (FDS-8.2): at most two at a time from one host. */
public interface TilePort {
    /** With [validators] the server is asked for the tile only if it has another one. */
    public suspend fun get(
        url: String,
        validators: TileValidators = TileValidators(),
    ): TileAnswer
}
