// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.impl.use
import kotlin.math.roundToInt

internal actual fun drawTarget(canvas: Canvas): DrawTarget = SkiaDrawTarget(canvas.skiaCanvas)

internal actual fun ImageBitmap.finished(): ImageBitmap = apply { asSkiaBitmap().setImmutable() }

internal actual fun ImageBitmap.release() = asSkiaBitmap().close()

internal actual fun Canvas.release() = skiaCanvas.close()

private class SkiaDrawTarget(
    private val canvas: org.jetbrains.skia.Canvas,
) : DrawTarget {
    override fun drawLines(
        segments: FloatArray,
        count: Int,
        argb: Int,
        widthPx: Float,
        hasRoundEnds: Boolean,
    ) {
        if (count == 0) return
        val paint =
            Paint().apply {
                color = argb
                strokeWidth = widthPx
                if (hasRoundEnds) strokeCap = PaintStrokeCap.ROUND
                isAntiAlias = widthPx > 0
            }
        paint.use { canvas.drawLines(segments.copyOf(count * VALUES_PER_LINE), it) }
    }

    override fun drawSymbols(
        centres: FloatArray,
        symbols: ByteArray,
        count: Int,
        pictures: List<ImageBitmap>,
    ) {
        val images = arrayOfNulls<Image>(pictures.size)
        for (i in 0..<count) {
            val symbol = symbols[i].toInt()
            val image =
                images[symbol]
                    ?: Image.makeFromBitmap(pictures[symbol].asSkiaBitmap()).also { images[symbol] = it }
            // Whole pixels: the picture is copied, not resampled
            val x = (centres[2 * i] - image.width / 2f).roundToInt()
            val y = (centres[2 * i + 1] - image.height / 2f).roundToInt()
            canvas.drawImage(image, x.toFloat(), y.toFloat())
        }
        images.forEach { it?.close() }
    }
}
