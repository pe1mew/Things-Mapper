// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Formats that network servers write in different ways (REQ-F-047, FDS-5.5). */
public object CodingRate {
    private val enumName = Regex("CR_(\\d+)_(\\d+)")

    /** Turns `CR_4_5` into `4/5`; every other form, such as `4/5LI`, stays as delivered. */
    public fun normalise(delivered: String): String =
        enumName.matchEntire(delivered)?.destructured?.let { (data, total) -> "$data/$total" } ?: delivered
}

public object NetId {
    private const val LENGTH = 6
    private val hex = Regex("[0-9A-Fa-f]{1,$LENGTH}")

    /** Six upper-case hexadecimal characters, filled up with zeros; null when [delivered] is no network id. */
    public fun format(delivered: String): String? = delivered.takeIf(hex::matches)?.uppercase()?.padStart(LENGTH, '0')
}
