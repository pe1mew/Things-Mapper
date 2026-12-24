// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.FixStore
import nl.pe1mew.thingsmapper.core.SessionId

internal class SqlFixes(
    private val access: DbAccess,
) : FixStore {
    override suspend fun append(
        session: SessionId,
        fix: Fix,
    ) {
        access.write { fixQueries.insert(fix.toRow(session)) }
    }

    override suspend fun between(
        session: SessionId,
        from: EpochNanos,
        to: EpochNanos,
    ): List<Fix> =
        access.read {
            fixQueries.between(session.value, from.value, to.value).executeAsList().map { it.toModel() }
        }
}
