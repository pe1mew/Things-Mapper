// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class Rfc3339Test {
    @Test
    fun readsUpToNanoseconds() {
        val expected =
            mapOf(
                "1970-01-01T00:00:00Z" to 0L,
                "1970-01-01T00:00:00.000000001Z" to 1L,
                "1969-12-31T23:59:59.5Z" to -500_000_000L,
                "2000-02-29T00:00:00z" to 951_782_400_000_000_000L,
                "2026-12-23T10:53:32.123456789+01:00" to 1_798_019_612_123_456_789L,
                "2026-12-23T04:23:32.123456789-05:30" to 1_798_019_612_123_456_789L,
            )
        expected.forEach { (text, nanos) -> assertEquals(EpochNanos(nanos), Rfc3339.parse(text), text) }
    }

    @Test
    fun refusesWhatIsNoTime() {
        val wrong =
            listOf(
                "",
                "2026-12-23",
                "2026-12-23T10:53:32",
                "2026-13-01T00:00:00Z",
                "2026-02-29T00:00:00Z",
                "2100-02-29T00:00:00Z",
                "2026-04-31T00:00:00Z",
                "2026-12-23T24:00:00Z",
                // The "zero time" of Go, and beyond 64 bits of nanoseconds
                "0001-01-01T00:00:00Z",
                "2262-12-31T00:00:00Z",
            )
        wrong.forEach { assertNull(Rfc3339.parse(it), it) }
    }
}
