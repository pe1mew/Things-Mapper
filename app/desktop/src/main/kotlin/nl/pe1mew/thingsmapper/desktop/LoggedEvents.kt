// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.EventStore
import nl.pe1mew.thingsmapper.core.Log
import nl.pe1mew.thingsmapper.core.LogLevel

/** The events of the diagnostics also go to the log, which keeps more of them than the database (FDS-13.1). */
internal class LoggedEvents(
    private val store: EventStore,
    private val log: Log,
) : EventStore by store {
    override suspend fun add(event: DiagnosticsEvent) {
        log.log(LogLevel.INFO, event.kind.name.lowercase()) { event.message }
        store.add(event)
    }
}
