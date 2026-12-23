// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.TileValidators
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** So many pictures stay in memory, or twice as many as the map shows if that is more. */
internal const val LEAST_IN_MEMORY = 64

/** A tile that the map shows for a shorter time, while it zooms or is thrown, is not downloaded. */
private val PASSING = 150.milliseconds

/** When the server does not say how long a tile is good (tile usage policy of OpenStreetMap). */
private val USUAL_LIFE = 7.days

/** A server that wants to be asked every time is asked this often at most. */
private val SHORTEST_LIFE = 5.minutes

/** A tile that the server does not have is asked for again after this time. */
private val ABSENT = 1.days

private val FIRST_PAUSE = 1.seconds
private val LONGEST_PAUSE = 5.minutes
private const val PAUSE_GROWS = 4
private const val MOST_FAILURES = 5
private val LOOK_AGAIN = 1.hours

/** What is known of a tile. */
internal class LoadedTile(
    val id: TileId,
    val wantedSince: Long,
) {
    var image: ImageBitmap? = null
    var style = MapStyle.STANDARD
    var validators = TileValidators()

    /** Null until the disk was looked at. */
    var freshUntil: EpochNanos? = null

    /** Somebody reads or gets it now. */
    var isBusy = false

    /** By the monotonic clock. */
    var notBefore = wantedSince
}

/** Decides which tile is read or downloaded next, and which one leaves the memory. */
internal class TileSchedule(
    private val clock: Clock,
) {
    /** The least recently used first. */
    private val tiles = LinkedHashMap<TileId, LoadedTile>()
    private var inView = emptyList<LoadedTile>()

    var style = MapStyle.STANDARD
        private set

    private var failures = 0
    private var pausedUntil = Long.MIN_VALUE

    fun image(id: TileId): ImageBitmap? {
        val tile = tiles.remove(id) ?: return null
        tiles[id] = tile
        return tile.image
    }

    /** The map shows these [ids] now, in this [style]. Returns the pictures that leave the memory. */
    fun want(
        ids: List<TileId>,
        style: MapStyle,
    ): List<ImageBitmap> {
        this.style = style
        val now = clock.monotonicNanos()
        inView = ids.map { id -> (tiles.remove(id) ?: LoadedTile(id, wantedSince = now)).also { tiles[id] = it } }
        val spare = tiles.values.filter { it !in inView && !it.isBusy }
        // What never came needs no place
        val (empty, pictures) = spare.partition { it.image == null && it.notBefore <= now }
        // What is in view stays until it is there in the new style
        val (useful, outdated) = pictures.partition { it.style == style }
        val surplus = tiles.size - empty.size - outdated.size - maxOf(LEAST_IN_MEMORY, 2 * ids.size)
        val leaving = outdated + useful.take(surplus.coerceAtLeast(0))
        (empty + leaving).forEach { tiles.remove(it.id) }
        return leaving.mapNotNull { it.image }
    }

    fun nextToRead(): LoadedTile? =
        inView.firstOrNull {
            !it.isBusy &&
                (it.freshUntil == null || (it.image != null && it.style != style))
        }

    fun nextToGet(): LoadedTile? = inView.firstOrNull { !it.isBusy && untilDue(it) <= Duration.ZERO }

    /** The time until a tile is due if nothing else changes. */
    fun untilNext(): Duration =
        inView
            .filter { !it.isBusy }
            .minOfOrNull(::untilDue)
            ?.coerceIn(1.milliseconds, LOOK_AGAIN) ?: LOOK_AGAIN

    private fun untilDue(tile: LoadedTile): Duration {
        val freshUntil = tile.freshUntil ?: return Duration.INFINITE
        val now = clock.monotonicNanos()
        val fresh = if (freshUntil == NEVER) Duration.ZERO else freshUntil - clock.now()
        return maxOf(
            fresh,
            PASSING - (now - tile.wantedSince).nanoseconds,
            (maxOf(tile.notBefore, pausedUntil, now) - now).nanoseconds,
        )
    }

    /** The server gave a tile, or said that the one at hand is good; it stays so for this time. */
    fun succeeded(
        tile: LoadedTile,
        freshFor: Duration?,
    ): EpochNanos {
        failures = 0
        return (clock.now() + (freshFor ?: USUAL_LIFE).coerceAtLeast(SHORTEST_LIFE)).also { tile.freshUntil = it }
    }

    fun isAbsent(tile: LoadedTile) {
        failures = 0
        tile.notBefore = clock.monotonicNanos() + ABSENT.inWholeNanoseconds
    }

    /** Leaves the server in peace, longer each time it fails. */
    fun failed(atLeast: Duration = Duration.ZERO) {
        var pause = FIRST_PAUSE
        repeat(failures) { pause *= PAUSE_GROWS }
        failures = (failures + 1).coerceAtMost(MOST_FAILURES)
        val until = clock.monotonicNanos() + maxOf(atLeast, minOf(pause, LONGEST_PAUSE)).inWholeNanoseconds
        pausedUntil = maxOf(pausedUntil, until)
    }

    companion object {
        /** For a tile that is not on the disk. */
        val NEVER = EpochNanos(Long.MIN_VALUE)
    }
}
