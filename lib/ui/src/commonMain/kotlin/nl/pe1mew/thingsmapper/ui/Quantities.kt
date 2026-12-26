// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.dbm
import nl.pe1mew.thingsmapper.ui.resources.hours
import nl.pe1mew.thingsmapper.ui.resources.kilometres
import nl.pe1mew.thingsmapper.ui.resources.metres
import nl.pe1mew.thingsmapper.ui.resources.minutes
import nl.pe1mew.thingsmapper.ui.resources.seconds
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration

/** Such as "12 s", "42 min" and "1 h 08". */
internal fun time(duration: Duration): Phrase {
    val passed = duration.coerceAtLeast(Duration.ZERO)
    val minutes = passed.inWholeMinutes
    return when {
        minutes < 1 -> {
            phrase(Res.string.seconds, phrase(passed.inWholeSeconds.toInt()))
        }

        minutes < MINUTES_PER_HOUR -> {
            phrase(Res.string.minutes, phrase(minutes.toInt()))
        }

        else -> {
            val rest = "${minutes % MINUTES_PER_HOUR}".padStart(2, '0')
            phrase(Res.string.hours, phrase(passed.inWholeHours.toInt()), Phrase.Verbatim(rest))
        }
    }
}

/** Such as "850 m", "6.3 km" and "21 km". */
internal fun distance(metres: Double): Phrase {
    val tenths = (metres / METRES_PER_TENTH).roundToLong()
    return when {
        metres.roundToInt() < METRES_PER_KM -> phrase(Res.string.metres, phrase(metres.roundToInt()))
        tenths < TEN_KM -> phrase(Res.string.kilometres, Phrase.Decimal(tenths))
        else -> phrase(Res.string.kilometres, phrase((metres / METRES_PER_KM).roundToInt()))
    }
}

internal fun whole(value: Double): Phrase = phrase(value.roundToInt())

internal fun decimal(value: Double): Phrase = Phrase.Decimal((value * TENTHS).roundToLong())

internal fun dbm(value: Double): Phrase = phrase(Res.string.dbm, phrase(value.roundToInt()))

private const val TENTHS = 10
private const val MINUTES_PER_HOUR = 60
private const val METRES_PER_KM = 1000
private const val METRES_PER_TENTH = 100

/** From here on without a tenth. */
private const val TEN_KM = 100
