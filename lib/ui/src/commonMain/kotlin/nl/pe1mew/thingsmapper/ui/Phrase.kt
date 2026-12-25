// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.dbm
import nl.pe1mew.thingsmapper.ui.resources.decimal_separator
import nl.pe1mew.thingsmapper.ui.resources.hours
import nl.pe1mew.thingsmapper.ui.resources.kilometres
import nl.pe1mew.thingsmapper.ui.resources.metres
import nl.pe1mew.thingsmapper.ui.resources.minutes
import nl.pe1mew.thingsmapper.ui.resources.parts
import nl.pe1mew.thingsmapper.ui.resources.seconds
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration

/** A text for the screen that is not yet in a language, so that a view model can choose it (REQ-F-102). */
internal sealed interface Phrase {
    /** A text of the resources with [args] filled in. */
    data class Known(
        val resource: StringResource,
        val args: List<Phrase> = emptyList(),
    ) : Phrase

    /** What is the same in every language: a name that the user or a server gave, or a whole number. */
    data class Verbatim(
        val text: String,
    ) : Phrase

    /** A number with the decimal sign of the language. */
    data class Decimal(
        val tenths: Long,
    ) : Phrase
}

internal fun phrase(
    resource: StringResource,
    vararg args: Phrase,
): Phrase = Phrase.Known(resource, args.toList())

internal fun phrase(number: Int): Phrase = Phrase.Verbatim(signed(number.toLong(), "${abs(number)}"))

/** Such as "12 s · −97 dBm". */
internal fun joined(parts: List<Phrase>): Phrase = parts.reduce { left, right -> phrase(Res.string.parts, left, right) }

@Suppress("SpreadOperator") // A text has two arguments at most
@Composable
internal fun Phrase.text(): String =
    when (this) {
        is Phrase.Known -> {
            val texts = args.map { it.text() }
            stringResource(resource, *texts.toTypedArray())
        }

        is Phrase.Verbatim -> {
            text
        }

        is Phrase.Decimal -> {
            val (whole, tenth) = abs(tenths) / TENTHS to abs(tenths) % TENTHS
            signed(tenths, "$whole${stringResource(Res.string.decimal_separator)}$tenth")
        }
    }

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

/** With the minus sign, which is as wide as a figure; a hyphen is not. */
private fun signed(
    value: Long,
    amount: String,
) = if (value < 0) "\u2212$amount" else amount

private const val TENTHS = 10
private const val MINUTES_PER_HOUR = 60
private const val METRES_PER_KM = 1000
private const val METRES_PER_TENTH = 100

/** From here on without a tenth. */
private const val TEN_KM = 100
