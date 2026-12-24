// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Rfc3339
import nl.pe1mew.thingsmapper.core.distanceM
import java.io.InputStream
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamReader
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

private const val CIRCLE = 360.0

/** Between points further apart in time the speed is unknown: there was no position. */
private val NEIGHBOUR = 5.seconds

/** A track, from GPX 1.1 or from the log of a receiver. */
fun parseTrack(input: InputStream): List<Sentences> {
    val bytes = input.readBytes()
    val isXml = bytes.decodeToString().trimStart('\uFEFF', ' ', '\r', '\n', '\t').startsWith("<")
    val track =
        if (isXml) {
            parseGpx(
                bytes.inputStream(),
            ).map(Fix::toSentences)
        } else {
            parseNmea(bytes.decodeToString().lineSequence())
        }
    require(track.isNotEmpty()) { "the track has no point with a time" }
    return track
}

/** The points with a time, in the order of their times. */
fun parseGpx(input: InputStream): List<Fix> {
    val factory = XMLInputFactory.newInstance()
    factory.setProperty(XMLInputFactory.SUPPORT_DTD, false)
    factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
    val reader = factory.createXMLStreamReader(input)
    val points = mutableListOf<Fix>()
    while (reader.hasNext()) {
        if (reader.next() == XMLStreamConstants.START_ELEMENT &&
            reader.localName == "trkpt"
        ) {
            reader.point()?.let(points::add)
        }
    }
    return points.sortedBy { it.time }.distinctBy { it.time }.withMotion()
}

private fun XMLStreamReader.point(): Fix? {
    val lat = getAttributeValue(null, "lat").toDouble()
    val lon = getAttributeValue(null, "lon").toDouble()
    val values = mutableMapOf<String, String>()
    var name = ""
    while (true) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> name = localName
            XMLStreamConstants.CHARACTERS -> if (name.isNotEmpty()) values.merge(name, text, String::plus)
            XMLStreamConstants.END_ELEMENT -> if (localName == "trkpt") break else name = ""
        }
    }
    val time = values["time"]?.let { Rfc3339.parse(it.trim()) } ?: return null
    return Fix(
        time = time,
        lat = lat,
        lon = lon,
        source = PositionLabel.NMEA,
        alt = values.number("ele"),
        hdop = values.number("hdop"),
        satellites = values.number("sat")?.toInt(),
        speed = values.number("speed"),
        bearing = values.number("course"),
    )
}

private fun Map<String, String>.number(name: String): Double? = get(name)?.trim()?.toDoubleOrNull()

/** A receiver tells speed and course; where the file does not, they follow from the next point, or the one before. */
private fun List<Fix>.withMotion(): List<Fix> =
    mapIndexed { i, fix ->
        val next = getOrNull(i + 1)?.takeIf { it.time - fix.time <= NEIGHBOUR }
        val last = getOrNull(i - 1)?.takeIf { fix.time - it.time <= NEIGHBOUR }
        val (a, b) = if (next != null) fix to next else (last ?: return@mapIndexed fix) to fix
        val distance = distanceM(a.lat, a.lon, b.lat, b.lon)
        fix.copy(
            speed = fix.speed ?: (distance / (b.time - a.time).toDouble(DurationUnit.SECONDS)),
            bearing = fix.bearing ?: if (distance > 0) course(a, b) else null,
        )
    }

private fun course(
    a: Fix,
    b: Fix,
): Double {
    val (lat1, lat2, turn) = listOf(a.lat, b.lat, b.lon - a.lon).map(Math::toRadians)
    val east = sin(turn) * cos(lat2)
    val north = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(turn)
    return (Math.toDegrees(atan2(east, north)) + CIRCLE) % CIRCLE
}
