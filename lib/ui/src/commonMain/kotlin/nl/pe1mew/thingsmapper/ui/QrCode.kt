// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.min

/** The squares of a QR code, [size] in a row, without the white edge around it. */
internal class QrCode(
    val size: Int,
    private val dark: BooleanArray,
) {
    init {
        require(dark.size == size * size)
    }

    /** Whether the square is black, counted from the left upper corner. */
    operator fun get(
        x: Int,
        y: Int,
    ): Boolean = dark[y * size + x]
}

/** Null when the [text] is too long for any code. */
internal expect fun qrCode(text: String): QrCode?

/** Black on white in every theme, and with the white edge: a scanner needs both. */
@Composable
internal fun QrPicture(
    code: QrCode,
    name: String,
    modifier: Modifier = Modifier,
) = Canvas(modifier.semantics { contentDescription = name }) {
    drawRect(Color.White)
    // Whole pixels, so that all squares are as large as each other
    val room = min(size.width, size.height)
    val side = (room / (code.size + 2 * EDGE)).toInt().coerceAtLeast(1).toFloat()
    val left = ((size.width - side * code.size) / 2).toInt()
    val top = ((size.height - side * code.size) / 2).toInt()
    for (y in 0..<code.size) {
        var x = 0
        while (x < code.size) {
            var end = x
            while (end < code.size && code[end, y]) end++
            if (end > x) drawRect(Color.Black, Offset(left + x * side, top + y * side), Size((end - x) * side, side))
            x = end + 1
        }
    }
}

/** In squares. */
private const val EDGE = 4
