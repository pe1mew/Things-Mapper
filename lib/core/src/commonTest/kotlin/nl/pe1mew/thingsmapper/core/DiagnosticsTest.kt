// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.TestClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DiagnosticsTest {
    private val memory = MemoryStorage(TestClock())
    private val diagnostics = Diagnostics(memory.stores.events, TestClock())

    @Test
    fun delaysHaveAMedianAndAHighFigure() {
        val none = DeliveryDelays()
        assertNull(none.medianMs)
        assertNull(none.percentile95Ms)
        val many = (1..100).fold(none) { delays, i -> delays.with(i * 100L + 50) }
        assertEquals(listOf<Long?>(5000, 9500), listOf(many.medianMs, many.percentile95Ms))
        // The network's clock may be a little ahead, and a proxy may deliver hours later
        assertEquals(-200, none.with(-150).medianMs)
        assertEquals(600_000, none.with(9_000_000).medianMs)
    }

    /** TC-DS-01, for the events. */
    @Test
    fun anEventHasNoSecrets() =
        runTest {
            diagnostics.record(EventKind.LINK, "refused: NNSXS.ABC.DEF")
            val stored = memory.stores.events
            assertEquals(
                "refused: ***",
                stored
                    .events()
                    .first()
                    .single()
                    .message,
            )
        }

    @Test
    fun anEventThatCannotBeStoredStopsNothing() =
        runTest {
            memory.beforeWrite = { error("disk full") }
            diagnostics.record(EventKind.LINK, "Connected")
        }

    @Test
    fun theLast20SamplesStay() =
        runTest {
            repeat(23) { diagnostics.parseError(ParseResult.Error(ParseError.NOT_JSON, "$it"), start) }
            assertEquals((3..22).map { "$it" }, diagnostics.samples.value.map { it.text })
            assertEquals(23, diagnostics.counters.value.parseErrorsInARow)
        }
}
