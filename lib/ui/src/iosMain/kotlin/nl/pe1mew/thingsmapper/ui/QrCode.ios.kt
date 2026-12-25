// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreImage.CIContext
import platform.CoreImage.CIFilter
import platform.CoreImage.CIImage
import platform.CoreImage.filterWithName
import platform.CoreImage.kCIContextUseSoftwareRenderer
import platform.CoreImage.kCIFormatRGBA8
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.setValue

internal actual fun qrCode(text: String): QrCode? =
    // With less to repair more fits in
    listOf("M", "L").firstNotNullOfOrNull { encode(text.encodeToByteArray(), it) }

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun encode(
    text: ByteArray,
    level: String,
): QrCode? {
    val filter = CIFilter.filterWithName("CIQRCodeGenerator")
    val data = text.usePinned { NSData.create(bytes = it.addressOf(0), length = text.size.toULong()) }
    filter?.setValue(data, forKey = "inputMessage")
    filter?.setValue(level, forKey = "inputCorrectionLevel")
    return filter?.outputImage?.let(::squares)
}

/** The system draws one pixel for each square, and an edge around them. */
@OptIn(ExperimentalForeignApi::class)
private fun squares(image: CIImage): QrCode? {
    val all = image.extent.useContents { size.width.toInt() }
    val pixels = ByteArray(all * all * BYTES)
    // Small enough to do without the graphics processor
    val context = CIContext.contextWithOptions(mapOf<Any?, Any?>(kCIContextUseSoftwareRenderer to true))
    pixels.usePinned {
        context.render(image, it.addressOf(0), (all * BYTES).toLong(), image.extent, kCIFormatRGBA8, null)
    }
    // Every pixel is opaque when it was drawn at all
    if (pixels[BYTES - 1] == 0.toByte()) return null

    fun isDark(
        x: Int,
        y: Int,
    ) = pixels[(y * all + x) * BYTES].toUByte() < GREY
    val edge = (0..<all).first { isDark(it, it) }
    val size = all - 2 * edge
    return QrCode(size, BooleanArray(size * size) { isDark(edge + it % size, edge + it / size) })
}

private const val BYTES = 4
private const val GREY: UByte = 128u
