// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.NodeList
import java.io.File
import java.io.StringWriter
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

/** Of a screen with the most pixels; Android makes the smaller ones out of it. */
private const val PIXELS_PER_DP = 4
private const val CANVAS = 108
private const val NOTIFICATION = 24

/**
 * Draws the layers of the master as pictures for the adaptive icon of Android, and the pin with its waves alone for
 * the notification (04 GUI design, section 2.5), into a folder of resources.
 */
fun main(args: Array<String>) {
    val (master, resources) = args.map(::File)
    val folder = resources.resolve("drawable-xxxhdpi").apply { mkdirs() }
    for (layer in listOf("background", "foreground", "monochrome")) {
        val svg = layerOf(master, layer) {}
        folder.resolve("ic_launcher_$layer.png").writeBytes(draw(svg, CANVAS * PIXELS_PER_DP))
    }
    val notification =
        layerOf(master, "monochrome") { group ->
            // The two roads are too fine at this size
            group.children().take(2).forEach(group::removeChild)
            group.ownerDocument.documentElement.setAttribute("viewBox", "30 19.5 60 60")
        }
    folder.resolve("ic_notification.png").writeBytes(draw(notification, NOTIFICATION * PIXELS_PER_DP))
}

private fun Node.children(): List<Element> = childNodes.elements()

private fun NodeList.elements(): List<Element> = (0 until length).map(::item).filterIsInstance<Element>()

private fun layerOf(
    master: File,
    layer: String,
    change: (Element) -> Unit,
): String {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(master)
    val root = document.documentElement
    val groups = root.children().filter { it.tagName == "g" }
    val kept = groups.single { it.getAttribute("id") == layer }
    (groups - kept).forEach(root::removeChild)
    kept.removeAttribute("display")
    change(kept)
    val text = StringWriter()
    TransformerFactory.newInstance().newTransformer().transform(DOMSource(document), StreamResult(text))
    return text.toString()
}

private fun draw(
    svg: String,
    size: Int,
): ByteArray {
    val sized = svg.replace(Regex("(width|height)=\"1024\""), "$1=\"$size\"")
    val surface = Surface.makeRaster(ImageInfo(size, size, ColorType.N32, ColorAlphaType.PREMUL))
    SVGDOM(Data.makeFromBytes(sized.toByteArray())).apply {
        setContainerSize(size.toFloat(), size.toFloat())
        render(surface.canvas)
    }
    return checkNotNull(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)).bytes
}
