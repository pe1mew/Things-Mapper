// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.IRect
import org.jetbrains.skia.Image
import java.io.File
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Computers round smooth edges differently: a Mac and a Raspberry Pi by up to 6 of 255 (measured 2026-12-24). */
private const val SAME_COLOUR = 8
private const val MOST_DIFFERENT = 20

/** Letters are compared by the mean colour of squares of this size, which must be this much alike. */
private const val SQUARE = 8
private const val SAME_LETTERS = 32

/** Pixels that differ get this colour, which no picture uses. */
private const val MARK = 0xFFFF00FF.toInt()

/** Compares a drawn picture with the approved one; part of the tests of every library that draws. */
internal object Golden {
    private val folder = File("src/jvmTest/resources/golden")
    private val drawings = File("build/golden")
    private val isUpdate = System.getProperty("golden") == "update"

    /** The [texts] are left out, because every system draws letters in its own way. */
    fun compare(
        name: String,
        image: Bitmap,
        texts: List<IntRect> = emptyList(),
    ) = compare(name, image, hasLetters = false) { at -> texts.any { it.contains(at) } }

    /** Where [isText], letters may be drawn in another way, but not be absent or have another colour. */
    fun compareWithLetters(
        name: String,
        image: Bitmap,
        isText: (IntOffset) -> Boolean,
    ) = compare(name, image, hasLetters = true, isText)

    private fun compare(
        name: String,
        image: Bitmap,
        hasLetters: Boolean,
        isText: (IntOffset) -> Boolean,
    ) {
        val file = folder.resolve("$name.png")
        if (isUpdate) {
            image.saveTo(file)
            return
        }
        assertTrue(file.exists(), "no approved picture $file; make it with -Pgolden=update and look at it")
        val expected = Bitmap.makeFromImage(Image.makeFromEncoded(file.readBytes()))
        assertEquals(expected.width to expected.height, image.width to image.height, name)
        val wrong = image.places(1).filter { difference(expected, image, it) > SAME_COLOUR && !isText(it) }
        val letters =
            if (hasLetters) image.places(SQUARE).filter { meanDifference(expected, image, it) > SAME_LETTERS } else null
        if (wrong.size <= MOST_DIFFERENT && letters.isNullOrEmpty()) return
        val most = wrong.maxOfOrNull { difference(expected, image, it) }
        val drawn = drawings.resolve("$name.png").also { image.saveTo(it) }
        wrong.forEach { expected.erase(MARK, IRect.makeXYWH(it.x, it.y, 1, 1)) }
        letters?.forEach { expected.erase(MARK, IRect.makeXYWH(it.x, it.y, SQUARE, SQUARE)) }
        val marked = drawings.resolve("$name-different.png").also { expected.saveTo(it) }
        val what = "${wrong.size} pixels, by at most $most, and the letters in ${letters?.size ?: 0} squares"
        throw AssertionError("$what are not as in $file: see $drawn and $marked")
    }

    /** The upper left corners of squares of [size] that lie wholly in the picture. */
    private fun Bitmap.places(size: Int): List<IntOffset> =
        (0..height - size step size).flatMap { y -> (0..width - size step size).map { x -> IntOffset(x, y) } }

    /** In the colour that differs most. */
    private fun difference(
        one: Bitmap,
        other: Bitmap,
        at: IntOffset,
    ): Int {
        val (a, b) = one.getColor(at.x, at.y) to other.getColor(at.x, at.y)
        return listOf(24, 16, 8, 0).maxOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) }
    }

    private fun meanDifference(
        one: Bitmap,
        other: Bitmap,
        corner: IntOffset,
    ): Int {
        val sums = IntArray(3)
        for (y in corner.y..<corner.y + SQUARE) {
            for (x in corner.x..<corner.x + SQUARE) {
                val (a, b) = one.getColor(x, y) to other.getColor(x, y)
                for (colour in sums.indices) sums[colour] += (a shr 8 * colour and 0xFF) - (b shr 8 * colour and 0xFF)
            }
        }
        return sums.maxOf { abs(it) } / (SQUARE * SQUARE)
    }

    private fun Bitmap.saveTo(file: File) {
        file.parentFile.mkdirs()
        file.writeBytes(checkNotNull(Image.makeFromBitmap(this).encodeToData(EncodedImageFormat.PNG)).bytes)
    }
}
