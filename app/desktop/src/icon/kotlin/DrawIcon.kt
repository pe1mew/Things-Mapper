// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.io.File

/**
 * Draws the inner 72 units of the master, the part meant for Linux and iOS, as a
 * square PNG without transparency, which the App Store requires.
 */
fun main(args: Array<String>) {
    val (master, output) = args.take(2).map(::File)
    val size = args[2].toInt()
    val whole = "viewBox=\"0 0 108 108\" width=\"1024\" height=\"1024\""
    val svg = master.readText()
    check(whole in svg) { "The canvas of $master has changed" }
    val inner = svg.replace(whole, "viewBox=\"18 18 72 72\" width=\"$size\" height=\"$size\"")

    val surface = Surface.makeRaster(ImageInfo(size, size, ColorType.N32, ColorAlphaType.OPAQUE))
    SVGDOM(Data.makeFromBytes(inner.toByteArray())).apply {
        setContainerSize(size.toFloat(), size.toFloat())
        render(surface.canvas)
    }
    val png = checkNotNull(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG))
    output.writeBytes(png.bytes)
}
