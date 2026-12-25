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
            diagnostics.record(EventType.LINK_FAILED, "refused: NNSXS.ABC.DEF")
            val stored = memory.stores.events
            assertEquals(
                "Failed: refused: ***",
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
            diagnostics.record(EventType.CONNECTED)
        }

    @Test
    fun theLast20SamplesStay() =
        runTest {
            repeat(23) { diagnostics.parseError(ParseResult.Error(ParseError.NOT_JSON, "$it"), start) }
            assertEquals((3..22).map { "$it" }, diagnostics.samples.value.map { it.text })
            assertEquals(23, diagnostics.counters.value.parseErrorsInARow)
        }

    /** The database keeps words; the screen gets the type back, to say it in the language of the user. */
    @Test
    fun anEventKnowsItsTypeAgain() {
        for (type in EventType.entries) {
            for (detail in listOf(null, "refused: by the server")) {
                val event = DiagnosticsEvent(start, type.kind, DiagnosticsEvent.message(type, detail))
                assertEquals(type to detail, event.type to event.detail)
            }
        }
        val other = DiagnosticsEvent(start, EventKind.LINK, "Something: new")
        assertEquals(null to "Something: new", other.type to other.detail)
        // The same words under another kind are something else
        assertNull(DiagnosticsEvent(start, EventKind.APP, "Connected").type)
    }

    @Test
    fun countsWhatIsLate() {
        diagnostics.delayed(500, isLate = false)
        diagnostics.delayed(30_000, isLate = true)
        with(diagnostics.counters.value) {
            assertEquals(1, late)
            assertEquals(30_000, delays.percentile95Ms)
        }
    }

    @Test
    fun countsWhyIsWithheldForEveryTarget() {
        fun item(
            target: TargetId,
            reason: WithheldReason?,
            state: OutboxState = OutboxState.WITHHELD,
        ) = OutboxItem(
            MeasurementId("m"),
            target,
            state,
            start,
            checkResult = reason?.let { CheckResult.Withheld(1, it, "") },
        )
        diagnostics.withheld(
            listOf(
                item(TargetId.TTNMAPPER, WithheldReason.SATELLITES),
                item(TargetId.CUSTOM, WithheldReason.SATELLITES),
                item(TargetId.TTNMAPPER, null, OutboxState.PENDING),
            ),
        )
        diagnostics.withheld(
            listOf(
                item(TargetId.TTNMAPPER, WithheldReason.SATELLITES),
                item(TargetId.TTNMAPPER, WithheldReason.HDOP),
                // The user lets it go to their own server all the same
                item(TargetId.CUSTOM, WithheldReason.HDOP, OutboxState.PENDING),
            ),
        )
        val expected =
            mapOf(
                TargetId.TTNMAPPER to mapOf(WithheldReason.SATELLITES to 2L, WithheldReason.HDOP to 1L),
                TargetId.CUSTOM to mapOf(WithheldReason.SATELLITES to 1L),
            )
        assertEquals(expected, diagnostics.counters.value.withheld)
    }
}
