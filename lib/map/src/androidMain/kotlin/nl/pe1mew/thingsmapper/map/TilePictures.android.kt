// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun decodeTile(bytes: ByteArray): ImageBitmap? {
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
    val fits = size.outWidth in 1..MOST_TILE_SIDE && size.outHeight in 1..MOST_TILE_SIDE
    return if (fits) BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.finished() else null
}
