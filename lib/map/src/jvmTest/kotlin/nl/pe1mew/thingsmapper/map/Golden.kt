// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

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

/** Pixels that differ get this colour, which the map does not use. */
private const val MARK = 0xFFFF00FF.toInt()

/** Compares a drawn map with its approved picture. */
internal object Golden {
    private val folder = File("src/jvmTest/resources/golden")
    private val drawings = File("build/map-images/golden")
    private val isUpdate = System.getProperty("golden") == "update"

    /** The [texts] are left out, because every system draws letters in its own way. */
    fun compare(
        name: String,
        image: Bitmap,
        texts: List<IntRect> = emptyList(),
    ) {
        val file = folder.resolve("$name.png")
        if (isUpdate) {
            image.saveTo(file)
            return
        }
        assertTrue(file.exists(), "no approved picture $file; make it with -Pgolden=update and look at it")
        val expected = Bitmap.makeFromImage(Image.makeFromEncoded(file.readBytes()))
        assertEquals(expected.width to expected.height, image.width to image.height, name)
        val wrong =
            (0..<image.height).flatMap { y -> (0..<image.width).map { x -> IntOffset(x, y) } }.filter { at ->
                difference(expected, image, at) > SAME_COLOUR && texts.none { it.contains(at) }
            }
        if (wrong.size <= MOST_DIFFERENT) return
        val most = wrong.maxOf { difference(expected, image, it) }
        val drawn = drawings.resolve("$name.png").also { image.saveTo(it) }
        wrong.forEach { expected.erase(MARK, IRect.makeXYWH(it.x, it.y, 1, 1)) }
        val marked = drawings.resolve("$name-different.png").also { expected.saveTo(it) }
        throw AssertionError("${wrong.size} pixels are not as in $file, by at most $most: see $drawn and $marked")
    }

    /** In the colour that differs most. */
    private fun difference(
        one: Bitmap,
        other: Bitmap,
        at: IntOffset,
    ): Int {
        val (a, b) = one.getColor(at.x, at.y) to other.getColor(at.x, at.y)
        return listOf(24, 16, 8, 0).maxOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) }
    }

    private fun Bitmap.saveTo(file: File) {
        file.parentFile.mkdirs()
        file.writeBytes(checkNotNull(Image.makeFromBitmap(this).encodeToData(EncodedImageFormat.PNG)).bytes)
    }
}
