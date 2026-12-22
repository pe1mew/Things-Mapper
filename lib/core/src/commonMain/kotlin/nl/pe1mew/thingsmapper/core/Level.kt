// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.min

/** The signal level of a reception (FDS-5.2, REQ-F-040). */
public object Level {
    /**
     * Returns `rssi + min(snr, 0)`: only an SNR below zero lowers the level.
     *
     * Without an [rssi] there is no level; without an [snr] the level is the [rssi].
     */
    public fun of(
        rssi: Dbm?,
        snr: Db?,
    ): Dbm? = rssi?.let { Dbm(it.value + min(snr?.value ?: 0.0, 0.0)) }
}
