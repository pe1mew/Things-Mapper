// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.TileValidators
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import kotlin.concurrent.Volatile

/** Starts every file; another number when the layout changes. */
private const val MARK = 0x544D5431

/** After cleaning up, this part of the room is in use, so that not every new tile needs another clean-up. */
private const val KEEP = 0.9

private const val MOST_TILE_BYTES = 1_000_000

/** A tile as it lies on the disk. */
internal class StoredTile(
    val bytes: ByteArray,
    val validators: TileValidators,
    /** Until then the server need not be asked for a newer one. */
    val freshUntil: EpochNanos,
)

/**
 * Keeps tiles on the disk, up to [maxBytes] (TDS-7.2), one file per tile. When it is full, the tiles go first that
 * were got or checked longest ago and not used since the start: writing down every use would wear out the memory
 * card of a Raspberry Pi. A tile that cannot be read counts as absent, and so does a disk that is full.
 */
public class TileStore internal constructor(
    private val folder: Path,
    maxBytes: Long,
    private val files: FileSystem,
) {
    public constructor(folder: String, maxBytes: Long) : this(folder.toPath(), maxBytes, FileSystem.SYSTEM)

    /** Another value counts from the next tile on, or from the next [trim]. */
    @Volatile
    public var maxBytes: Long = maxBytes

    private val lock = Mutex()
    private var total: Long? = null
    private val usedLock = Mutex()
    private val used = mutableSetOf<Path>()

    internal suspend fun read(
        source: TileSource,
        id: TileId,
    ): StoredTile? {
        val path = path(source, id)
        // Without the lock: a clean-up of a large store takes long, and the map waits for this
        val tile = orNull { if (files.exists(path)) files.read(path) { readTile() } else null }
        if (tile != null) usedLock.withLock { used += path }
        return tile
    }

    internal suspend fun write(
        source: TileSource,
        id: TileId,
        tile: StoredTile,
    ): Unit =
        lock.withLock {
            orNull {
                val path = path(source, id)
                val before = size() - files.sizeOf(path)
                val fresh = path.parent!! / "${path.name}.new"
                files.createDirectories(path.parent!!)
                // Never half a tile under its own name, also when the power fails
                files.write(fresh) { writeTile(tile) }
                files.atomicMove(fresh, path)
                usedLock.withLock { used += path }
                total = before + files.sizeOf(path)
                if (before + files.sizeOf(path) > maxBytes) cleanUp()
            }
        }

    /** Removes what does not fit any more. */
    public suspend fun trim(): Unit = lock.withLock { orNull { if (size() > maxBytes) cleanUp() } }

    /** Removes every tile (REQ-F-051). */
    public suspend fun clear(): Unit =
        lock.withLock {
            orNull { files.deleteRecursively(folder) }
            usedLock.withLock { used.clear() }
            total = null
        }

    /** The room that the tiles take, in bytes. */
    public suspend fun bytes(): Long = lock.withLock { orNull { size() } ?: 0 }

    private fun size(): Long = total ?: tiles().sumOf { files.sizeOf(it) }.also { total = it }

    private fun tiles(): List<Path> =
        if (files.exists(folder)) {
            files.listRecursively(folder).filter { files.metadataOrNull(it)?.isRegularFile == true }.toList()
        } else {
            emptyList()
        }

    private suspend fun cleanUp() {
        var left = size()
        val used = usedLock.withLock { used.toSet() }
        val oldest = tiles().sortedWith(compareBy({ it in used }, { files.metadataOrNull(it)?.lastModifiedAtMillis }))
        for (path in oldest) {
            if (left <= maxBytes * KEEP) break
            left -= files.sizeOf(path)
            files.delete(path)
        }
        total = left
    }

    private fun path(
        source: TileSource,
        id: TileId,
    ) = folder / source.id / "${id.z}" / "${id.x}" / "${id.y}"

    private inline fun <T> orNull(action: () -> T): T? =
        try {
            action()
        } catch (_: IOException) {
            null
        }
}

private fun FileSystem.sizeOf(path: Path): Long = metadataOrNull(path)?.size ?: 0

private fun BufferedSink.writeTile(tile: StoredTile) {
    writeInt(MARK)
    writeLong(tile.freshUntil.value)
    writeText(tile.validators.etag)
    writeText(tile.validators.lastModified)
    writeInt(tile.bytes.size)
    write(tile.bytes)
}

/** Throws an `EOFException`, which is an `IOException`, when the file ends too early. */
private fun BufferedSource.readTile(): StoredTile? {
    if (readInt() != MARK) return null
    val freshUntil = EpochNanos(readLong())
    val validators = TileValidators(readText(), readText())
    val size = readInt()
    return if (size in 1..MOST_TILE_BYTES) StoredTile(readByteArray(size.toLong()), validators, freshUntil) else null
}

private fun BufferedSink.writeText(text: String?) {
    val bytes = text.orEmpty().encodeToByteArray()
    writeInt(bytes.size)
    write(bytes)
}

private fun BufferedSource.readText(): String? {
    val size = readInt()
    if (size !in 0..MOST_TILE_BYTES) throw IOException("no text")
    return readUtf8(size.toLong()).ifEmpty { null }
}
