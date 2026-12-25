// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Rfc3339

private const val KNOT = 0.514444
private const val METRES_PER_HDOP = 5
private const val MINUTES = 60
private const val HUNDRED = 100
private const val MAX_LAT = 90
private const val MAX_LON = 180
private const val MAX_COURSE = 360.0
private const val WITH_HEIGHT = 3

/** Measured: 0 is no position, 6 estimated, 7 entered by hand and 8 simulated. */
private val measured = 1..5
private val qualities = 0..8
private val modes = 1..WITH_HEIGHT

private val number = Regex("""-?(\d+(\.\d*)?|\.\d+)""")
private val timeOfDay = Regex("""((?:[01]\d|2[0-3])[0-5]\d[0-5]\d)(\.\d{0,9})?\d*""")
private val date = Regex("""(\d\d)(\d\d)(\d\d)""")

/** The place of the fields in a sentence. */
private object Rmc {
    const val TIME = 1
    const val STATUS = 2
    const val LAT = 3
    const val LON = 5
    const val SPEED = 7
    const val COURSE = 8
    const val DATE = 9
}

private object Gga {
    const val TIME = 1
    const val LAT = 2
    const val LON = 4
    const val QUALITY = 6
    const val SATELLITES = 7
    const val HDOP = 8
    const val HEIGHT = 9
}

private const val GSA_MODE = 2

/** A sentence with a value that cannot be right. */
private class FaultyField : Exception()

private fun demand(isRight: Boolean) {
    if (!isRight) throw FaultyField()
}

private class Place(
    val lat: Double,
    val lon: Double,
)

private class RmcHalf(
    val clock: String?,
    val time: EpochNanos?,
    val isValid: Boolean,
    val place: Place?,
    val speed: Double?,
    val course: Double?,
)

private class GgaHalf(
    val clock: String?,
    val isMeasured: Boolean,
    val satellites: Int?,
    val hdop: Double?,
    val height: Double?,
)

/** Makes positions out of sentences by the rules of document 13 §4; no position before [builtAt]. */
internal class NmeaPositions(
    private val builtAt: EpochNanos,
) {
    private var rmc: RmcHalf? = null
    private var gga: GgaHalf? = null
    private var hasHeight = true

    /** What became of a sentence. */
    sealed interface Result {
        /** Wrong or damaged: left out. */
        data object Faulty : Result

        /** Right; [fix] is there when it completes a position. */
        class Right(
            val fix: Fix?,
        ) : Result
    }

    fun read(text: String): Result {
        val sentence = readSentence(text) ?: return Result.Faulty
        return try {
            Result.Right(take(sentence))
        } catch (_: FaultyField) {
            Result.Faulty
        }
    }

    private fun take(sentence: Sentence): Fix? {
        when (sentence.name) {
            "RMC" -> rmc = sentence.rmc().also { if (gga?.clock != it.clock) gga = null }
            "GGA" -> gga = sentence.gga().also { if (rmc?.clock != it.clock) rmc = null }
            "GSA" -> sentence.whole(GSA_MODE, modes)?.let { hasHeight = it == WITH_HEIGHT }
        }
        val first = rmc
        val second = gga
        if (first == null || second == null) return null
        rmc = null
        gga = null
        return fix(first, second)
    }

    private fun fix(
        rmc: RmcHalf,
        gga: GgaHalf,
    ): Fix? {
        val time = rmc.time?.takeIf { it >= builtAt }
        val place = rmc.place.takeIf { rmc.isValid && gga.isMeasured }
        return if (time == null || place == null || gga.hdop == null) {
            null
        } else {
            Fix(
                time = time,
                lat = place.lat,
                lon = place.lon,
                source = PositionLabel.NMEA,
                alt = gga.height.takeIf { hasHeight },
                accuracyM = gga.hdop * METRES_PER_HDOP,
                hdop = gga.hdop,
                satellites = gga.satellites,
                speed = rmc.speed,
                bearing = rmc.course,
            )
        }
    }
}

private fun Sentence.rmc(): RmcHalf {
    val clock = clock(Rmc.TIME)
    val day = this[Rmc.DATE]?.let { date.matchEntire(it) ?: throw FaultyField() }
    val time =
        if (clock == null || day == null) {
            null
        } else {
            val (d, m, y) = day.destructured
            Rfc3339.parse("20$y-$m-${d}T${clock}Z") ?: throw FaultyField()
        }
    return RmcHalf(
        clock,
        time,
        isValid = this[Rmc.STATUS] == "A",
        place = place(Rmc.LAT, Rmc.LON),
        speed = decimal(Rmc.SPEED)?.also { demand(it >= 0) }?.times(KNOT),
        course = decimal(Rmc.COURSE)?.also { demand(it in 0.0..MAX_COURSE) }?.rem(MAX_COURSE),
    )
}

private fun Sentence.gga(): GgaHalf {
    // The position comes from RMC; here it is only checked
    place(Gga.LAT, Gga.LON)
    return GgaHalf(
        clock(Gga.TIME),
        isMeasured = whole(Gga.QUALITY, qualities) in measured,
        satellites = whole(Gga.SATELLITES, 0..Int.MAX_VALUE),
        hdop = decimal(Gga.HDOP)?.also { demand(it >= 0) }?.takeIf { it > 0 },
        height = decimal(Gga.HEIGHT),
    )
}

private fun Sentence.decimal(index: Int): Double? =
    this[index]?.let { text ->
        demand(number.matches(text))
        text.toDouble()
    }

private fun Sentence.whole(
    index: Int,
    range: IntRange,
): Int? = this[index]?.let { text -> text.toIntOrNull()?.takeIf { it in range } ?: throw FaultyField() }

/** The time of the day as `hh:mm:ss.f`, without zeros at the end, so that two sentences can be compared. */
private fun Sentence.clock(index: Int): String? =
    this[index]?.let { text ->
        val match = timeOfDay.matchEntire(text) ?: throw FaultyField()
        val (hhmmss, fraction) = match.destructured
        hhmmss.chunked(2).joinToString(":") + fraction.trimEnd('0').trimEnd('.')
    }

private fun Sentence.place(
    latAt: Int,
    lonAt: Int,
): Place? {
    val lat = degrees(latAt, MAX_LAT, "N", "S")
    val lon = degrees(lonAt, MAX_LON, "E", "W")
    return if (lat == null || lon == null) null else Place(lat, lon)
}

/** Degrees and minutes in one number, with the side of the equator or of Greenwich in the next field. */
private fun Sentence.degrees(
    index: Int,
    limit: Int,
    positive: String,
    negative: String,
): Double? =
    decimal(index)?.let { value ->
        val whole = (value / HUNDRED).toInt()
        val minutes = value - whole * HUNDRED
        val side = this[index + 1]
        val degrees = whole + minutes / MINUTES
        demand(value >= 0 && minutes < MINUTES && degrees <= limit)
        demand(side == positive || side == negative)
        if (side == negative) -degrees else degrees
    }
