// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import kotlin.math.roundToInt

internal actual fun drawTarget(canvas: Canvas): DrawTarget = SkiaDrawTarget(canvas.skiaCanvas)

internal actual fun ImageBitmap.finished(): ImageBitmap = apply { asSkiaBitmap().setImmutable() }

private class SkiaDrawTarget(
    private val canvas: org.jetbrains.skia.Canvas,
) : DrawTarget {
    override fun drawLines(
        segments: FloatArray,
        count: Int,
        argb: Int,
        widthPx: Float,
    ) {
        if (count == 0) return
        val paint =
            Paint().apply {
                color = argb
                strokeWidth = widthPx
                isAntiAlias = widthPx > 0
            }
        canvas.drawLines(segments.copyOf(count * VALUES_PER_LINE), paint)
    }

    override fun drawSymbols(
        centres: FloatArray,
        symbols: ByteArray,
        count: Int,
        pictures: List<ImageBitmap>,
    ) {
        val images = pictures.map { Image.makeFromBitmap(it.asSkiaBitmap()) }
        for (i in 0..<count) {
            val image = images[symbols[i].toInt()]
            // Whole pixels: the picture is copied, not resampled
            val x = (centres[2 * i] - image.width / 2f).roundToInt()
            val y = (centres[2 * i + 1] - image.height / 2f).roundToInt()
            canvas.drawImage(image, x.toFloat(), y.toFloat())
        }
    }
}
