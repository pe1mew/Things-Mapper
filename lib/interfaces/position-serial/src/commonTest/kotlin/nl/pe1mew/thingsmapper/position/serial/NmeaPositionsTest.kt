// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Rfc3339
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal fun time(text: String): EpochNanos = checkNotNull(Rfc3339.parse(text))

internal val builtAt = time("2026-12-01T00:00:00Z")

/** Document 13 §8. */
internal const val GGA = "\$GPGGA,143204.000,5205.1660,N,00507.1220,E,1,09,0.90,4.2,M,43.6,M,,*6B"
internal const val GSA = "\$GPGSA,A,3,02,05,07,13,15,18,21,29,30,,,,1.60,0.90,1.32*08"
internal const val RMC = "\$GPRMC,143204.000,A,5205.1660,N,00507.1220,E,26.93,271.40,231226,,,A*56"

/** TC-PO-20: the lines of document 13 §8 and variants of them. */
class NmeaPositionsTest {
    private val expected =
        Fix(
            time = time("2026-12-23T14:32:04Z"),
            lat = 52.0861,
            lon = 5.1187,
            source = PositionLabel.NMEA,
            alt = 4.2,
            accuracyM = 4.5,
            hdop = 0.9,
            satellites = 9,
            speed = 13.85,
            bearing = 271.4,
        )

    /** With the checksum that belongs to it. */
    private fun sealed(body: String) =
        "$" + body + "*" +
            body
                .fold(0) { sum, c -> sum xor c.code }
                .toString(16)
                .uppercase()
                .padStart(2, '0')

    private fun String.with(
        index: Int,
        value: String,
    ) = sealed(
        drop(1)
            .substringBefore('*')
            .split(',')
            .toMutableList()
            .also { it[index] = value }
            .joinToString(","),
    )

    private fun NmeaPositions.fixes(vararg lines: String) =
        lines.mapNotNull { assertIs<NmeaPositions.Result.Right>(read(it), it).fix }

    private fun fix(vararg lines: String) = NmeaPositions(builtAt).fixes(*lines).singleOrNull()

    private fun assertFaulty(line: String) =
        assertEquals(NmeaPositions.Result.Faulty, NmeaPositions(builtAt).read(line), line)

    private fun assertSame(
        expected: Fix,
        actual: Fix?,
    ) {
        assertNotNull(actual)
        assertEquals(expected.lat, actual.lat, 1e-9)
        assertEquals(expected.lon, actual.lon, 1e-9)
        assertEquals(assertNotNull(expected.accuracyM), assertNotNull(actual.accuracyM), 1e-9)
        assertEquals(assertNotNull(expected.speed), assertNotNull(actual.speed), 0.005)
        val rest =
            actual.copy(
                lat = expected.lat,
                lon = expected.lon,
                accuracyM = expected.accuracyM,
                speed = expected.speed,
            )
        assertEquals(expected, rest)
    }

    @Test
    fun aReceiverForGpsAlone() {
        assertSame(expected, fix(GGA, GSA, RMC))
        assertSame(expected, fix(RMC, GGA))
    }

    @Test
    fun aReceiverForSeveralSystems() {
        val lines =
            arrayOf(
                "\$GNRMC,143204.00,A,5205.16600,N,00507.12200,E,26.93,271.40,231226,,,A*78",
                "\$GNGGA,143204.00,5205.16600,N,00507.12200,E,1,12,0.62,4.2,M,43.6,M,,*42",
            )
        assertSame(expected.copy(accuracyM = 3.1, hdop = 0.62, satellites = 12), fix(*lines))
    }

    @Test
    fun noPositionYet() {
        val lines =
            arrayOf(
                "\$GPGGA,143150.000,,,,,0,03,,,M,,M,,*79",
                "\$GPRMC,143150.000,V,,,,,,,231226,,,N*49",
                "\$GPGGA,,,,,,0,00,,,M,,M,,*66",
                "\$GPRMC,,V,,,,,,,,,,N*53",
            )
        assertNull(fix(*lines))
    }

    @Test
    fun aDamagedSentenceIsFaulty() {
        assertFaulty(GGA.substringBefore('*'))
        assertFaulty(GGA.dropLast(1))
        assertFaulty(GGA.dropLast(2) + "6C")
        assertFaulty(GGA.replace("5205", "5206"))
        assertFaulty("$*00")
        assertFaulty("$")
    }

    @Test
    fun aSentenceHasAtMost120Characters() {
        val room = 120 - "\$GPTXT,*00".length
        val longest = sealed("GPTXT," + "x".repeat(room))
        assertEquals(120, longest.length)
        assertNull(fix(longest))
        assertFaulty(sealed("GPTXT," + "x".repeat(room + 1)))
    }

    @Test
    fun aValueThatCannotBeRightIsFaulty() {
        val inGga =
            listOf(1 to "243204", 1 to "146004", 1 to "143260", 1 to "14320", 2 to "9000.0001", 2 to "5260.0000") +
                listOf(2 to "-5205.1660", 2 to "NaN", 3 to "X", 3 to "", 4 to "18000.0001", 5 to "N") +
                listOf(6 to "9", 6 to "x", 7 to "-1", 8 to "-0.9", 8 to "1e1", 8 to "0x1", 9 to "high")
        inGga.forEach { (index, value) -> assertFaulty(GGA.with(index, value)) }
        val inRmc = listOf(1 to "1432:4", 7 to "-1", 8 to "360.01", 9 to "300226", 9 to "231326", 9 to "23122026")
        inRmc.forEach { (index, value) -> assertFaulty(RMC.with(index, value)) }
        assertFaulty(GSA.with(2, "4"))
    }

    @Test
    fun twoHalvesOfDifferentTimesAreNoPosition() {
        assertNull(fix(GGA, RMC.with(1, "143205.000")))
        assertNull(fix(GGA, RMC.with(1, "143205.000"), GGA))
        assertNull(fix(RMC, GGA.with(1, "143204.100")))
        // Written with other decimals it is the same time
        assertSame(expected, fix(GGA, RMC.with(1, "143204")))
    }

    @Test
    fun everyPairIsUsedOnce() {
        val positions = NmeaPositions(builtAt)
        assertEquals(1, positions.fixes(GGA, RMC, GGA).size)
        assertEquals(1, positions.fixes(RMC).size)
    }

    @Test
    fun onlyAMeasuredPositionCounts() {
        assertNull(fix(GGA, RMC.with(2, "V")))
        for (quality in listOf("0", "6", "7", "8", "")) assertNull(fix(GGA.with(6, quality), RMC), quality)
        for (quality in 1..5) assertNotNull(fix(GGA.with(6, "$quality"), RMC), "$quality")
        assertNull(fix(GGA.with(8, ""), RMC))
        assertNull(fix(GGA.with(8, "0.0"), RMC))
        assertNull(fix(GGA, RMC.with(3, "")))
        assertNull(fix(GGA, RMC.with(9, "")))
    }

    @Test
    fun withoutAHeightTheRestStays() {
        val flat = expected.copy(alt = null)
        assertSame(flat, fix(GSA.with(2, "2"), GGA, RMC))
        assertSame(flat, fix(GGA.with(9, ""), RMC))
        assertSame(expected, fix(GSA.with(2, "2"), GSA, GGA, RMC))
        assertSame(expected.copy(alt = -3.5), fix(GGA.with(9, "-3.5"), RMC))
    }

    @Test
    fun whatMayBeMissing() {
        val bare =
            assertNotNull(
                fix(
                    GGA.with(7, ""),
                    RMC.with(7, "").replaceFirst("271.40", "").let {
                        sealed(it.drop(1).substringBefore('*'))
                    },
                ),
            )
        assertNull(bare.satellites)
        assertNull(bare.speed)
        assertNull(bare.bearing)
        assertEquals(0.0, fix(GGA, RMC.with(8, "360.0"))?.bearing)
    }

    @Test
    fun aDateBeforeTheBuildIsWrong() {
        assertNull(fix(GGA, RMC.with(9, "301126")))
        assertNotNull(fix(GGA, RMC.with(9, "011226")))
        // The moment of the build itself is still right
        assertNotNull(
            fix(
                GGA.with(1, "000000"),
                sealed(
                    RMC
                        .with(1, "000000")
                        .drop(1)
                        .substringBefore('*')
                        .replace("231226", "011226"),
                ),
            ),
        )
        // 1024 weeks back: a receiver that has counted its weeks round
        assertNull(fix(GGA, RMC.with(9, "090507")))
    }

    @Test
    fun southAndWest() {
        val fix =
            assertNotNull(
                fix(GGA, RMC.with(4, "S").let { it.drop(1).substringBefore('*').replace(",E,", ",W,") }.let(::sealed)),
            )
        assertEquals(-52.0861, fix.lat, 1e-9)
        assertEquals(-5.1187, fix.lon, 1e-9)
    }

    @Test
    fun theChangeOfDay() {
        val last =
            fix(
                GGA.with(1, "235959.5"),
                RMC
                    .with(1, "235959.5")
                    .let {
                        it.drop(1).substringBefore('*').replace("231226", "311226")
                    }.let(::sealed),
            )
        assertEquals(time("2026-12-31T23:59:59.5Z"), last?.time)
        val first =
            fix(
                GGA.with(1, "000000.0"),
                RMC
                    .with(1, "000000.0")
                    .let {
                        it.drop(1).substringBefore('*').replace("231226", "010127")
                    }.let(::sealed),
            )
        assertEquals(time("2027-01-01T00:00:00Z"), first?.time)
    }

    @Test
    fun otherSentencesAreIgnored() {
        assertNull(fix(GGA, "\$GPGSV,1,1,00*79", sealed("PGRMC,A,x,y"), sealed("GP")))
        assertSame(expected, fix(GGA, sealed("PGRMC,A,x,y"), sealed("PMTK001,0,3"), RMC))
    }
}
