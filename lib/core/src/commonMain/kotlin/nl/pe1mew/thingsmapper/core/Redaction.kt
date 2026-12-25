// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Masks what must never be stored or shown (FDS-13.2). */
public object Redaction {
    private const val MASK = "\"***\""
    private val secretName =
        Regex("key|password|token|secret|authorization|stream[_-]?code", RegexOption.IGNORE_CASE)
    private val apiKey = Regex("""NNSXS[^\s"',;<>)}\]]*""", RegexOption.IGNORE_CASE)

    /**
     * Masks the whole value of every member of [text] whose name points to a secret, and every API
     * key of The Things Stack. The text may be cut off or no valid JSON at all.
     */
    public fun json(text: String): String {
        val out = StringBuilder(text.length)
        var at = 0
        while (at < text.length) {
            if (text[at] != '"') {
                out.append(text[at++])
                continue
            }
            val end = endOfString(text, at)
            out.append(text, at, end)
            val value = startOfValue(text, end)
            if (value != null && value < text.length && secretName.containsMatchIn(text.substring(at, end))) {
                out.append(text, end, value).append(MASK)
                at = endOfValue(text, value)
            } else {
                at = end
            }
        }
        return out.replace(apiKey, "***")
    }

    /** The place after the closing quote of the string that opens at [open]. */
    private fun endOfString(
        text: String,
        open: Int,
    ): Int {
        var at = open + 1
        while (at < text.length && text[at] != '"') at += if (text[at] == '\\') 2 else 1
        return minOf(at + 1, text.length)
    }

    /** Where the value starts when the string before [at] is the name of a member. */
    private fun startOfValue(
        text: String,
        at: Int,
    ): Int? {
        val colon = skipSpace(text, at)
        return if (text.getOrNull(colon) == ':') skipSpace(text, colon + 1) else null
    }

    private fun skipSpace(
        text: String,
        from: Int,
    ): Int {
        var at = from
        while (at < text.length && text[at].isWhitespace()) at++
        return at
    }

    private fun endOfValue(
        text: String,
        start: Int,
    ): Int {
        var at = start
        var depth = 0
        do {
            when (text.getOrNull(at)) {
                '{', '[' -> depth++
                '}', ']' -> depth--
            }
            at = if (text.getOrNull(at) == '"') endOfString(text, at) else at + 1
            // Inside an object or a list every character belongs to it; a bare value ends before one of these
            val ends = depth == 0 && (text[start] in "\"{[" || text.getOrElse(at) { '}' } in ",}] \n")
        } while (at < text.length && !ends)
        return minOf(at, text.length)
    }
}
