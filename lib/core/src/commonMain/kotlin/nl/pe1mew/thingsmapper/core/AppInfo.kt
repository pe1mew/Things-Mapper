// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Which copy of the app this is; every session keeps it. */
public data class AppInfo(
    val version: String,
    /** Such as `linux`. */
    val platform: String,
    /** The system with its version, such as `Debian GNU/Linux 12`. */
    val system: String,
    val builtAt: EpochNanos,
) {
    /** What the app calls itself towards every server (FDS §3.4). */
    public val userAgent: String get() = "ThingsMapper/$version ($platform; ${system.filter(::isPlain).trim()})"

    /** A header has no other characters, and these would end the part between the brackets. */
    private fun isPlain(char: Char) = char in ' '..'~' && char !in "();"
}
