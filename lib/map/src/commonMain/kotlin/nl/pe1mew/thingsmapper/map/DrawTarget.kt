// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap

/** Where the layers are drawn (ADR-0003): many shapes per call, because each call into the drawing library costs. */
internal interface DrawTarget {
    /**
     * Lines as x1, y1, x2, y2; only the first [count]. With a width of 0 they are one pixel wide and not smoothed.
     * With [hasRoundEnds] no gap shows where two of them meet.
     */
    fun drawLines(
        segments: FloatArray,
        count: Int,
        argb: Int,
        widthPx: Float,
        hasRoundEnds: Boolean = false,
    )

    /** Symbols with their centre at x, y; [symbols] has the number of the picture in [pictures]. */
    fun drawSymbols(
        centres: FloatArray,
        symbols: ByteArray,
        count: Int,
        pictures: List<ImageBitmap>,
    )
}

/** Draws on the canvas of the platform, whose calls take whole arrays; those of Compose do not. */
internal expect fun drawTarget(canvas: Canvas): DrawTarget

/** Tells the platform that a picture does not change any more, so that drawing it copies nothing. */
internal expect fun ImageBitmap.finished(): ImageBitmap

/** Gives the memory back at once: the garbage collector does not see how large a picture is, and comes late. */
internal expect fun ImageBitmap.release()

/** The same for the canvas of a picture, which holds on to it. */
internal expect fun Canvas.release()

/** Draws a picture that does not change any more. */
internal fun picture(
    width: Int,
    height: Int,
    draw: (Canvas) -> Unit,
): ImageBitmap {
    val image = ImageBitmap(width, height)
    val canvas = Canvas(image)
    var done = false
    try {
        draw(canvas)
        done = true
    } finally {
        canvas.release()
        if (!done) image.release()
    }
    return image.finished()
}
