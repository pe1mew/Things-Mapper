// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.ImageComposeScene
import java.util.Locale

/** Runs [block] on a computer whose user speaks [language]. */
internal fun <T> inLanguage(
    language: String,
    block: () -> T,
): T {
    val before = Locale.getDefault()
    Locale.setDefault(Locale.forLanguageTag(language))
    return try {
        block()
    } finally {
        Locale.setDefault(before)
    }
}

/** What the screen shows for a phrase. */
internal fun Phrase.shownIn(language: String): String =
    inLanguage(language) {
        var shown = ""
        ImageComposeScene(1, 1) { shown = text() }.apply { render() }.close()
        shown
    }

internal val Phrase.shown get() = shownIn("en")
