// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import nl.pe1mew.thingsmapper.core.EpochNanos
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField

private const val NANOS_PER_SECOND = 1_000_000_000L
private const val DIGITS_OF_NANOS = 9

/** The place of these fields in a sentence. */
private const val RMC_DATE = 9
private const val GLL_TIME = 5

private val timeOfDay =
    DateTimeFormatterBuilder()
        .appendPattern("HHmmss.")
        .appendFraction(ChronoField.NANO_OF_SECOND, 0, DIGITS_OF_NANOS, false)
        .toFormatter()

private fun LocalDateTime.toEpochNanos() = EpochNanos(toEpochSecond(ZoneOffset.UTC) * NANOS_PER_SECOND + nano)

/**
 * A log of a receiver, moment by moment. Its lines are kept as they are; only when a replay moves the times are
 * those of RMC, GGA and GLL replaced. What comes before the first date is left out.
 */
fun parseNmea(lines: Sequence<String>): List<Sentences> {
    val moments = mutableListOf<Pair<LocalTime, MutableList<String>>>()
    for (line in lines.map(String::trim).filter(String::isNotEmpty)) {
        val time = line.time()
        if (time != null && time != moments.lastOrNull()?.first) moments += time to mutableListOf()
        moments.lastOrNull()?.second?.add(line)
    }
    var date: LocalDate? = null
    return moments.mapNotNull { (time, lines) ->
        date = lines.firstNotNullOfOrNull { it.date() } ?: date
        date?.atTime(time)?.toEpochNanos()?.let { at -> Sentences(at) { shown -> lines.map { it.moved(at, shown) } } }
    }
}

/** The fields of a sentence whose checksum is right, else null. */
private fun String.fields(): List<String>? {
    val body = removePrefix("$").substringBefore('*')
    return body
        .split(
            ',',
        ).takeIf { startsWith('$') && substringAfter('*', "").equals(checksum(body), ignoreCase = true) }
}

/** Which field has the time; other sentences have none that the mapper reads. */
private fun timeField(fields: List<String>): Int? =
    when (fields[0].drop(2)) {
        "RMC", "GGA" -> 1
        "GLL" -> GLL_TIME
        else -> null
    }

private fun String.time(): LocalTime? {
    val text = fields()?.let { fields -> timeField(fields)?.let(fields::getOrNull) }.orEmpty()
    // The parser of Java wants a dot when there may be a fraction
    return parsed { LocalTime.parse(if ('.' in text) text else "$text.", timeOfDay) }
}

private fun String.date(): LocalDate? {
    val text = fields()?.takeIf { it[0].endsWith("RMC") }?.getOrNull(RMC_DATE).orEmpty()
    return parsed { LocalDate.parse(text, dateFormat) }
}

private fun <T> parsed(parse: () -> T): T? =
    try {
        parse()
    } catch (_: DateTimeException) {
        null
    }

private fun String.moved(
    from: EpochNanos,
    to: EpochNanos,
): String {
    val fields = if (from == to) null else fields()?.toMutableList()
    val index = fields?.let(::timeField)
    if (fields == null || index == null || fields.getOrNull(index).isNullOrEmpty()) return this
    val utc = to.utc()
    fields[index] = utc.format(timeFormat)
    if (fields[0].endsWith("RMC") && fields.size > RMC_DATE) fields[RMC_DATE] = utc.format(dateFormat)
    return sentence(fields.joinToString(","))
}
