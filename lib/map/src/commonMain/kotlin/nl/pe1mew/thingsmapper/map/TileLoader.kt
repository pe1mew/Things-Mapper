// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private const val DOWNLOADS = 2
private val REFUSED_PAUSE = 5.minutes

/** A frame on its way to the screen may still need a picture. */
private val RELEASE_AFTER = 200.milliseconds

/** Answers that say that there is no such tile. */
private val GONE = setOf(204, 400, 404, 410)

/**
 * Brings the tiles in view from memory, from the disk or from the server (TDS-7.2). It gets no tile that is not in
 * view, none again before its time is over, and then only if the server has a newer one (REQ-NF-006). An old tile is
 * shown until the new one is there, also for days without a network.
 *
 * For one map, and used from one thread, that of its frames; decoding and the disk run on [background].
 */
public class TileLoader internal constructor(
    private val source: TileSource,
    private val port: TilePort,
    private val store: TileStore?,
    clock: Clock,
    private val background: CoroutineDispatcher,
    private val pictures: TilePictures,
) : TileImages {
    public constructor(source: TileSource, port: TilePort, store: TileStore?, clock: Clock) :
        this(source, port, store, clock, Dispatchers.Default, PlatformTilePictures)

    private val schedule = TileSchedule(clock)
    private val changes = MutableStateFlow(0)
    private var arrived by mutableIntStateOf(0)

    private val styles = MutableStateFlow(MapStyle.STANDARD)
    private var latestStyle by mutableStateOf(styles.value)

    override val zooms: IntRange get() = source.zooms
    override val attribution: Attribution get() = source.attribution

    /** Another style takes the tiles from the disk again, not from the server (TC-MA-16). */
    override var style: MapStyle
        get() = latestStyle
        set(value) {
            latestStyle = value
            styles.value = value
        }

    override fun image(id: TileId): ImageBitmap? {
        // Read, so that a tile that comes draws a frame
        check(arrived >= 0)
        return schedule.image(id)
    }

    override suspend fun load(wanted: Flow<List<TileId>>): Unit =
        coroutineScope {
            launch { work(schedule::nextToRead, { Duration.INFINITE }) { read(it) } }
            repeat(DOWNLOADS) { launch { work(schedule::nextToGet, schedule::untilNext) { get(it) } } }
            combine(wanted, styles, ::Pair).collect { (ids, style) ->
                schedule.want(ids, style).forEach { releaseLater(it) }
                changes.update { it + 1 }
            }
        }

    private fun CoroutineScope.releaseLater(image: ImageBitmap) {
        launch {
            delay(RELEASE_AFTER)
            pictures.release(image)
        }
    }

    /** Does one tile after the other, and waits when there is none. */
    private suspend fun work(
        next: () -> LoadedTile?,
        untilNext: () -> Duration,
        action: suspend CoroutineScope.(LoadedTile) -> Unit,
    ): Unit =
        coroutineScope {
            while (true) {
                val seen = changes.value
                val tile = next()
                if (tile == null) {
                    withTimeoutOrNull(untilNext()) { changes.first { it != seen } }
                    continue
                }
                tile.isBusy = true
                try {
                    action(tile)
                } finally {
                    tile.isBusy = false
                }
                changes.update { it + 1 }
            }
        }

    private suspend fun CoroutineScope.read(tile: LoadedTile) {
        val style = schedule.style
        val stored = withContext(background) { store?.read(source, tile.id) }
        val image = stored?.let { withContext(background) { pictures.decode(it.bytes, style) } }
        tile.style = style
        if (stored != null && image != null) {
            tile.validators = stored.validators
            show(tile, image)
            tile.freshUntil = stored.freshUntil
        } else {
            // Not even for a tile in another style, or the server would only say that it is still the same
            tile.validators = TileValidators()
            tile.freshUntil = TileSchedule.NEVER
        }
    }

    private fun CoroutineScope.show(
        tile: LoadedTile,
        image: ImageBitmap,
    ) {
        tile.image?.let { releaseLater(it) }
        tile.image = image
        arrived++
    }

    private suspend fun CoroutineScope.get(tile: LoadedTile) {
        when (val answer = port.get(source.url(tile.id), tile.validators)) {
            is TileAnswer.Tile -> {
                take(tile, answer)
            }

            is TileAnswer.NotModified -> {
                keep(tile, answer)
            }

            is TileAnswer.NoAnswer -> {
                schedule.failed()
            }

            is TileAnswer.Refused -> {
                if (answer.status in GONE) {
                    schedule.isAbsent(tile)
                } else {
                    schedule.failed(maxOf(REFUSED_PAUSE, answer.retryAfter ?: Duration.ZERO))
                }
            }
        }
    }

    private suspend fun CoroutineScope.take(
        tile: LoadedTile,
        answer: TileAnswer.Tile,
    ) {
        val style = schedule.style
        val image = withContext(background) { pictures.decode(answer.bytes, style) }
        if (image == null) {
            // Such as the page of a hotspot that wants a login
            schedule.failed(REFUSED_PAUSE)
            return
        }
        tile.style = style
        tile.validators = answer.validators
        val freshUntil = schedule.succeeded(tile, answer.freshFor)
        show(tile, image)
        if (!answer.mayStore) return
        withContext(background) {
            store?.write(source, tile.id, StoredTile(answer.bytes, answer.validators, freshUntil))
        }
    }

    private suspend fun keep(
        tile: LoadedTile,
        answer: TileAnswer.NotModified,
    ) {
        val freshUntil = schedule.succeeded(tile, answer.freshFor)
        withContext(background) {
            store?.read(source, tile.id)?.let {
                store.write(source, tile.id, StoredTile(it.bytes, it.validators, freshUntil))
            }
        }
    }
}
