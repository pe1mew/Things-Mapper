// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ios

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalLevelTest {
    @Test
    fun passesTheValuesToTheLibrary() {
        assertEquals(-127.5, SignalLevel.dbm(rssi = -120.0, snr = -7.5))
    }
}
