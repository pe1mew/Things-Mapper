// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ios

import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.Level

/** `Level` of the library `core` for Swift, which does not see Kotlin's value classes. */
public object SignalLevel {
    /** The level in dBm of a reception with [rssi] in dBm and [snr] in dB. */
    public fun dbm(
        rssi: Double,
        snr: Double,
    ): Double = checkNotNull(Level.of(Dbm(rssi), Db(snr))).value
}
