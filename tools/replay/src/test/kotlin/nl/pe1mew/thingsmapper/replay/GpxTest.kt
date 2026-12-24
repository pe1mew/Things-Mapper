// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import nl.pe1mew.thingsmapper.core.Fix
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GpxTest {
    private fun gpx(points: String) =
        """<?xml version="1.0"?>
        <gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1">
        <metadata><time>2020-01-01T00:00:00Z</time></metadata>
        <wpt lat="1" lon="1"><time>2020-01-01T00:00:00Z</time></wpt>
        <trk><name>x</name><trkseg>$points</trkseg></trk></gpx>"""

    private fun point(
        second: Int,
        lat: Double = 52.0,
        lon: Double = 5.0,
        more: String = "",
    ) = """<trkpt lat="$lat" lon="$lon"><time>2026-12-23T14:32:${"%02d".format(second)}Z</time>$more</trkpt>"""

    private fun parse(points: String): List<Fix> = parseGpx(gpx(points).byteInputStream())

    @Test
    fun aPointHasAllThatTheFileTells() {
        val more =
            "<ele> 4.2 </ele><sat>12</sat><hdop>0.62</hdop><extensions><t:x xmlns:t=\"u\"><t:speed>13.9</t:speed>" +
                "<t:course>271.4</t:course></t:x></extensions>"
        val fix = parse(point(4, 52.0861, 5.1187, more)).single()
        assertEquals(time("2026-12-23T14:32:04Z"), fix.time)
        assertEquals(
            listOf(52.0861, 5.1187, 4.2, 0.62, 13.9, 271.4),
            fix.run { listOf(lat, lon, alt, hdop, speed, bearing) },
        )
        assertEquals(12, fix.satellites)
    }

    @Test
    fun pointsWithoutATimeAreLeftOutAndTheRestIsInOrder() {
        val fixes = parse(point(9, 52.3) + """<trkpt lat="50" lon="5"/>""" + point(3, 52.1) + point(3, 52.2))
        assertEquals(listOf(52.1, 52.3), fixes.map { it.lat })
    }

    /** 0.001 degree is 111.2 m. After 14:32:06 there is a gap. */
    @Test
    fun speedAndCourseFollowFromTheNeighbours() {
        val east = 5.001
        val fixes =
            parse(
                point(0) + point(4, 52.001) + point(5, 52.001) + point(6, 52.001, east) + point(40, 53.0) +
                    point(50, 54.0),
            )
        assertEquals(27.8, assertNotNull(fixes[0].speed), 0.01)
        assertEquals(0.0, assertNotNull(fixes[0].bearing), 1e-6)
        assertEquals(0.0, fixes[1].speed)
        assertNull(fixes[1].bearing)
        for (fix in fixes.slice(2..3)) {
            assertEquals(68.46, assertNotNull(fix.speed), 0.01)
            assertEquals(90.0, assertNotNull(fix.bearing), 0.01)
        }
        assertEquals(listOf(null, null), fixes.drop(4).map { it.speed })
        assertEquals(270.0, assertNotNull(parse(point(1, lon = east) + point(2)).first().bearing), 0.01)
    }

    @Test
    fun theKindOfTheFileIsRecognised() {
        val fromGpx = parseTrack(("\uFEFF" + gpx(point(4))).byteInputStream())
        assertEquals(listOf(time("2026-12-23T14:32:04Z")), fromGpx.map { it.time })
        val fromLog =
            parseTrack(
                fromGpx
                    .single()
                    .at(fromGpx.single().time)
                    .joinToString("\r\n")
                    .byteInputStream(),
            )
        assertEquals(fromGpx.map { it.time }, fromLog.map { it.time })
        assertFailsWith<IllegalArgumentException> { parseTrack("text".byteInputStream()) }
        assertFailsWith<IllegalArgumentException> { parseTrack(gpx("").byteInputStream()) }
    }

    @Test
    fun aFileCannotReadOtherFiles() {
        val text = gpx(point(4, more = "<ele>&other;</ele>"))
        val attack = text.replace("<gpx ", "<!DOCTYPE gpx [<!ENTITY other SYSTEM \"file:///etc/hosts\">]><gpx ")
        assertFails { parseGpx(attack.byteInputStream()) }
    }
}
