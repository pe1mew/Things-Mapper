// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private const val KNOT = 0.514444
private const val MINUTES = 60
private const val MINUTE_DECIMALS = 100_000L

/** For a track that does not tell them: without HDOP the mapper takes no position (document 13 §4). */
private const val USUAL_HDOP = 0.9
private const val USUAL_SATELLITES = 9
private const val FLAT = 2
private const val WITH_HEIGHT = 3

internal val timeFormat = DateTimeFormatter.ofPattern("HHmmss.SS", Locale.ROOT)
internal val dateFormat = DateTimeFormatter.ofPattern("ddMMyy", Locale.ROOT)

/** What a receiver sends for one moment. */
class Sentences(
    val time: EpochNanos,
    private val write: (EpochNanos) -> List<String>,
) {
    /** With the time and date of [shown] in them. */
    fun at(shown: EpochNanos): List<String> = write(shown)
}

/** The sentences of document 13 for this fix. */
fun Fix.toSentences(): Sentences =
    Sentences(time) { shown ->
        val utc = shown.utc()
        val lat = degrees(lat, width = 2, 'N', 'S')
        val lon = degrees(lon, width = 3, 'E', 'W')
        val hdop = "%.2f".format(Locale.ROOT, hdop ?: USUAL_HDOP)
        val speed = speed?.let { "%.2f".format(Locale.ROOT, it / KNOT) }.orEmpty()
        val course = bearing?.let { "%.2f".format(Locale.ROOT, it) }.orEmpty()
        val height = alt?.let { "%.1f".format(Locale.ROOT, it) }.orEmpty()
        val used = "%02d".format(satellites ?: USUAL_SATELLITES)
        val time = utc.format(timeFormat)
        listOf(
            sentence("GNRMC,$time,A,$lat,$lon,$speed,$course,${utc.format(dateFormat)},,,A"),
            sentence("GNGGA,$time,$lat,$lon,1,$used,$hdop,$height,M,,M,,"),
            sentence("GNGSA,A,${if (alt == null) FLAT else WITH_HEIGHT},,,,,,,,,,,,,,$hdop,"),
        )
    }

internal fun EpochNanos.utc(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochSecond(0, value), ZoneOffset.UTC)

/** Degrees and minutes in one number, as NMEA has it. */
private fun degrees(
    value: Double,
    width: Int,
    positive: Char,
    negative: Char,
): String {
    // Rounded first, or 59.999999 minutes would become 60
    val units = (abs(value) * MINUTES * MINUTE_DECIMALS).roundToLong()
    val perDegree = MINUTES * MINUTE_DECIMALS
    val minutes = (units % perDegree).toDouble() / MINUTE_DECIMALS
    val side = if (value < 0) negative else positive
    return "%0${width}d%08.5f,%c".format(Locale.ROOT, units / perDegree, minutes, side)
}

internal fun sentence(body: String): String = "$" + body + "*" + checksum(body)

internal fun checksum(body: String) = "%02X".format(body.fold(0) { sum, c -> sum xor c.code })
