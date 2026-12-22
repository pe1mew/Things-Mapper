// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.io.File

private const val SIZE = 512

/** Draws the inner 72 units of the master, the part meant for Linux, as a square PNG. */
fun main(args: Array<String>) {
    val (master, output) = args.map(::File)
    val whole = "viewBox=\"0 0 108 108\" width=\"1024\" height=\"1024\""
    val svg = master.readText()
    check(whole in svg) { "The canvas of $master has changed" }
    val inner = svg.replace(whole, "viewBox=\"18 18 72 72\" width=\"$SIZE\" height=\"$SIZE\"")

    val surface = Surface.makeRasterN32Premul(SIZE, SIZE)
    SVGDOM(Data.makeFromBytes(inner.toByteArray())).apply {
        setContainerSize(SIZE.toFloat(), SIZE.toFloat())
        render(surface.canvas)
    }
    val png = checkNotNull(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG))
    output.writeBytes(png.bytes)
}
