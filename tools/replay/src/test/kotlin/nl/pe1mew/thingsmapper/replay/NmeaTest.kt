// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Rfc3339
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal fun time(text: String): EpochNanos = checkNotNull(Rfc3339.parse(text))

/** The sentences of document 13 §8. */
class NmeaTest {
    private val fix =
        Fix(
            time = time("2026-12-23T14:32:04Z"),
            lat = 52.0861,
            lon = 5.1187,
            source = PositionLabel.NMEA,
            alt = 4.2,
            hdop = 0.62,
            satellites = 12,
            speed = 26.93 * 0.514444,
            bearing = 271.4,
        )
    private val log =
        """
        ${'$'}GPGSV,1,1,00*79
        ${'$'}GPGGA,143204.000,5205.1660,N,00507.1220,E,1,09,0.90,4.2,M,43.6,M,,*6B
        ${'$'}GPGSA,A,3,02,05,07,13,15,18,21,29,30,,,,1.60,0.90,1.32*08
        ${'$'}GPRMC,143204.000,A,5205.1660,N,00507.1220,E,26.93,271.40,231226,,,A*56
        ${'$'}GPRMC,143205.000,A,5205.1660,N,00507.1220,E,26.93,271.40,231226,,,A*57
        ${'$'}GPGGA,143205.000,5205.1660,N,00507.1220,E,1,09,0.90,4.2,M,43.6,M,,*00
        """.trimIndent().lines()

    private fun Fix.lines(shown: EpochNanos = time) = toSentences().at(shown)

    @Test
    fun aFixIsWhatAReceiverSends() {
        val expected =
            listOf(
                "\$GNRMC,143204.00,A,5205.16600,N,00507.12200,E,26.93,271.40,231226,,,A*78",
                "\$GNGGA,143204.00,5205.16600,N,00507.12200,E,1,12,0.62,4.2,M,,M,,",
                "\$GNGSA,A,3,,,,,,,,,,,,,,0.62,",
            )
        val lines = fix.lines()
        assertEquals(expected[0], lines[0])
        assertEquals(expected.drop(1), lines.drop(1).map { it.substringBefore('*') })
        lines.forEach { line ->
            val sum = line.substring(1, line.indexOf('*')).fold(0) { sum, c -> sum xor c.code }
            assertEquals(sum, line.substringAfter('*').toInt(16))
        }
    }

    @Test
    fun southAndWestAndAlmostAWholeDegree() {
        val lines = fix.copy(lat = -0.99999999, lon = -9.5).lines()
        assertTrue("A,0100.00000,S,00930.00000,W," in lines[0], lines[0])
        assertTrue(",0100.00000,S,00930.00000,W,1," in lines[1], lines[1])
        val nearZero = fix.copy(lat = 0.5, lon = 0.25).lines()
        assertTrue("A,0030.00000,N,00015.00000,E," in nearZero[0], nearZero[0])
    }

    @Test
    fun whatATrackDoesNotTellIsLeftOutOrUsual() {
        val bare = Fix(fix.time, fix.lat, fix.lon, PositionLabel.NMEA)
        val (rmc, gga, gsa) = bare.lines()
        assertTrue(",E,,,231226," in rmc, rmc)
        assertTrue(",E,1,09,0.90,,M,,M,," in gga, gga)
        assertTrue(gsa.startsWith("\$GNGSA,A,2,"), gsa)
    }

    @Test
    fun aFixAtAnotherTime() {
        val lines = fix.lines(time("2027-01-02T03:04:05.678Z"))
        assertTrue(lines[0].startsWith("\$GNRMC,030405.67,A,") && ",020127,,,A*" in lines[0], lines[0])
        assertTrue(lines[1].startsWith("\$GNGGA,030405.67,"), lines[1])
    }

    @Test
    fun aLogIsReadMomentByMoment() {
        val moments = parseNmea(log.asSequence())
        assertEquals(listOf(fix.time, fix.time + 1.seconds), moments.map { it.time })
        assertEquals(log.drop(1), moments.flatMap { it.at(it.time) })
    }

    @Test
    fun aLogAtAnotherTime() {
        val wrong = "\$GPRMC,143204.000,A,5205.1660,N,00507.1220,E,26.93,271.40,231226,,,A*00"
        val gll = "\$GPGLL,5205.1660,N,00507.1220,E,143204.000,A,A*59"
        val moments = parseNmea(sequenceOf(log[1], wrong, gll, log[2], log[3]))
        val lines = moments.single().at(time("2027-01-02T03:04:05.5Z"))
        assertTrue(lines[0].startsWith("\$GPGGA,030405.50,5205.1660,N,"), lines[0])
        assertEquals(wrong, lines[1])
        assertTrue(lines[2].startsWith("\$GPGLL,5205.1660,N,00507.1220,E,030405.50,A,A*"), lines[2])
        assertEquals(log[2], lines[3])
        assertTrue("030405.50,A,5205.1660,N,00507.1220,E,26.93,271.40,020127,,,A*" in lines[4], lines[4])
        // It reads as a log again, so the checksums are right
        assertEquals(time("2027-01-02T03:04:05.5Z"), parseNmea(lines.asSequence()).single().time)
    }

    /** The date changes in RMC; GGA alone takes the last one. */
    @Test
    fun aLogAcrossMidnight() {
        fun at(text: String) = fix.lines(time(text))
        val before = at("2026-12-31T23:59:59.5Z")
        val moments = parseNmea((before + at("2027-01-01T00:00:00Z") + at("2027-01-01T00:00:01Z")[1]).asSequence())
        val first = time("2026-12-31T23:59:59.5Z")
        assertEquals(listOf(first, first + 500.milliseconds, first + 1500.milliseconds), moments.map { it.time })
    }

    @Test
    fun aLogWithoutADateHasNoMoments() {
        assertEquals(0, parseNmea(sequenceOf("text", "", log[1], log[2])).size)
        assertEquals(0, parseNmea(sequenceOf("\$GPRMC,,V,,,,,,,,,,N*53")).size)
    }
}
