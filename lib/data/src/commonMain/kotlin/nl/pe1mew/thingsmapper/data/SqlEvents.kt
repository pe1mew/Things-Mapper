// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.flow.Flow
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventKind
import nl.pe1mew.thingsmapper.core.EventStore

private const val KEPT = 500L

internal class SqlEvents(
    private val access: DbAccess,
) : EventStore {
    override suspend fun add(event: DiagnosticsEvent) {
        access.write {
            diagnosticsEventQueries.insert(event.at.value, event.kind.name, event.message)
            diagnosticsEventQueries.trim(KEPT)
        }
    }

    override fun events(): Flow<List<DiagnosticsEvent>> =
        access.watch("diagnostics_event") {
            diagnosticsEventQueries.all().executeAsList().map {
                DiagnosticsEvent(EpochNanos(it.at), EventKind.valueOf(it.kind), it.message)
            }
        }
}
