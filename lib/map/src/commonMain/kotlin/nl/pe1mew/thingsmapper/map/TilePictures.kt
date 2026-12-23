// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap

/** More pixels than this along a side a tile does not have: a small file may hold a very large picture. */
internal const val MOST_TILE_SIDE = 1024

/** Makes pictures of tiles; a test has pictures of its own. */
internal interface TilePictures {
    /** Null when the bytes are no picture, or one that is too large. */
    fun decode(
        bytes: ByteArray,
        style: MapStyle,
    ): ImageBitmap?

    fun release(image: ImageBitmap)
}

internal object PlatformTilePictures : TilePictures {
    override fun decode(
        bytes: ByteArray,
        style: MapStyle,
    ): ImageBitmap? = decodeTile(bytes)?.let { style.applyTo(it) }

    override fun release(image: ImageBitmap) = image.release()
}

internal expect fun decodeTile(bytes: ByteArray): ImageBitmap?
