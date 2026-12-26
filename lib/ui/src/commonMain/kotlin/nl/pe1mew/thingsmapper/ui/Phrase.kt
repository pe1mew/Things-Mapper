// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.decimal_separator
import nl.pe1mew.thingsmapper.ui.resources.parts
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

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
            decimalText(stringResource(Res.string.decimal_separator))
        }
    }

/** As [text], outside a screen. */
@Suppress("SpreadOperator") // A text has two arguments at most
internal suspend fun Phrase.load(): String =
    when (this) {
        is Phrase.Known -> {
            val texts = args.map { it.load() }
            getString(resource, *texts.toTypedArray())
        }

        is Phrase.Verbatim -> {
            text
        }

        is Phrase.Decimal -> {
            decimalText(getString(Res.string.decimal_separator))
        }
    }

private fun Phrase.Decimal.decimalText(separator: String): String {
    val (whole, tenth) = abs(tenths) / TENTHS to abs(tenths) % TENTHS
    return signed(tenths, "$whole$separator$tenth")
}

/** With the minus sign, which is as wide as a figure; a hyphen is not. */
private fun signed(
    value: Long,
    amount: String,
) = if (value < 0) "\u2212$amount" else amount

private const val TENTHS = 10
