// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import android.graphics.Paint
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.roundToInt

internal actual fun drawTarget(canvas: Canvas): DrawTarget = AndroidDrawTarget(canvas.nativeCanvas)

internal actual fun ImageBitmap.finished(): ImageBitmap = apply { prepareToDraw() }

internal actual fun ImageBitmap.release() = asAndroidBitmap().recycle()

/** Nothing to do: it goes with its bitmap. */
internal actual fun Canvas.release() = Unit

private class AndroidDrawTarget(
    private val canvas: android.graphics.Canvas,
) : DrawTarget {
    override fun drawLines(
        segments: FloatArray,
        count: Int,
        argb: Int,
        widthPx: Float,
        hasRoundEnds: Boolean,
    ) {
        val paint =
            Paint().apply {
                isAntiAlias = widthPx > 0
                color = argb
                strokeWidth = widthPx
                if (hasRoundEnds) strokeCap = Paint.Cap.ROUND
            }
        canvas.drawLines(segments, 0, count * VALUES_PER_LINE, paint)
    }

    override fun drawSymbols(
        centres: FloatArray,
        symbols: ByteArray,
        count: Int,
        pictures: List<ImageBitmap>,
    ) {
        val bitmaps = pictures.map { it.asAndroidBitmap() }
        for (i in 0..<count) {
            val bitmap = bitmaps[symbols[i].toInt()]
            // Whole pixels: the picture is copied, not resampled
            val x = (centres[2 * i] - bitmap.width / 2f).roundToInt()
            val y = (centres[2 * i + 1] - bitmap.height / 2f).roundToInt()
            canvas.drawBitmap(bitmap, x.toFloat(), y.toFloat(), null)
        }
    }
}
