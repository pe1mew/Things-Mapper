// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.ui.resources.Res

/** A part of the app that others have made. */
@Immutable
internal data class Library(
    val name: String,
    val holder: String,
    /** Its SPDX identifier, or what else says it. */
    val licence: String,
    val platforms: Set<String>,
) {
    /** The page with the text; null where the app has none. */
    val page: AboutPage? get() = AboutPage.entries.find { it.licence == licence && it.parent == AboutPage.LIBRARIES }

    fun isOn(platform: String): Boolean {
        val place = if (platform in phones) platform else COMPUTER
        return ALL in platforms || place in platforms
    }

    companion object {
        private const val ALL = "all"
        private const val COMPUTER = "computer"

        /** One in a line, as `libraries.txt` explains itself. */
        fun read(text: String): List<Library> =
            text.lines().filterNot { it.isBlank() || it.startsWith("#") }.map { line ->
                val parts = line.split('|').map(String::trim).iterator()
                Library(parts.next(), parts.next(), parts.next(), parts.next().split(' ').toSet())
            }
    }
}

/** The lines of a text file for a screen of any width: a paragraph is one line. */
internal fun paragraphs(text: String): List<String> =
    text
        .split(Regex("\\n\\s*\\n"))
        .map { part -> part.lines().joinToString(" ") { it.trim() }.trim() }
        .filter { it.isNotEmpty() }

internal suspend fun readFile(name: String): String = Res.readBytes("files/$name").decodeToString()
