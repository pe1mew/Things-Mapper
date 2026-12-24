// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.EventKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** The events of the diagnostics (FDS-13.1). */
public abstract class EventStoreContract : StorageContract() {
    @Test
    public fun theLast500EventsStay(): TestResult =
        test {
            assertEquals(emptyList(), events.events().first())
            // The clock may be set back: the order in which they came counts
            val all = (0..<507).map { DiagnosticsEvent(exampleTime(-it), EventKind.entries[it % 6], "event '$it'") }
            all.forEach { events.add(it) }
            assertEquals(all.takeLast(500), events.events().first())
        }
}
