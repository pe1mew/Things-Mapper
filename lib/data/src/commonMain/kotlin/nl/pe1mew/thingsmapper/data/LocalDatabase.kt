// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EventStore
import nl.pe1mew.thingsmapper.core.FixStore
import nl.pe1mew.thingsmapper.core.MeasurementStore
import nl.pe1mew.thingsmapper.core.OutboxStore
import nl.pe1mew.thingsmapper.core.ProfileStore
import nl.pe1mew.thingsmapper.core.SessionStore
import nl.pe1mew.thingsmapper.core.TargetStateStore

/** The local database (TDS-5.1, ADR-0005); every platform has its own `openDatabase`. */
public class LocalDatabase internal constructor(
    internal val access: DbAccess,
    clock: Clock,
) {
    public val sessions: SessionStore = SqlSessions(access)
    public val measurements: MeasurementStore = SqlMeasurements(access)
    public val fixes: FixStore = SqlFixes(access)
    public val outbox: OutboxStore = SqlOutbox(access, clock)
    public val targets: TargetStateStore = SqlTargetStates(access)
    public val profiles: ProfileStore = SqlProfiles(access, clock)

    public val events: EventStore = SqlEvents(access)

    /** After the last write; nothing can be used any more. */
    public suspend fun close() {
        access.close()
    }
}
