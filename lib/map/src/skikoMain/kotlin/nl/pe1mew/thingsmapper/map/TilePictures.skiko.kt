// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.impl.use

internal actual fun decodeTile(bytes: ByteArray): ImageBitmap? =
    // Skia throws something of its own for each way to be no picture
    runCatching {
        Data.makeFromBytes(bytes).use { data -> Codec.makeFromData(data).use { it.picture() } }
    }.getOrNull()

/** In the format of the screen, so that a frame only copies it. */
private fun Codec.picture(): ImageBitmap? {
    if (maxOf(width, height) > MOST_TILE_SIDE) return null
    val bitmap = Bitmap()
    bitmap.allocN32Pixels(width, height)
    readPixels(bitmap)
    return bitmap.setImmutable().asComposeImageBitmap()
}
