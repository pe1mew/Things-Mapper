// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.flow.Flow
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ProfileStore

internal class SqlProfiles(
    private val access: DbAccess,
    private val clock: Clock,
) : ProfileStore {
    override fun profiles(): Flow<List<Profile>> =
        access.watch("profile") { profileQueries.all().executeAsList().map { it.toModel() } }

    override suspend fun save(profile: Profile) {
        access.write {
            val now = clock.now().value
            val createdAt = profileQueries.createdAt(profile.id.value).executeAsOneOrNull() ?: now
            profileQueries.save(profile.toRow(createdAt, updatedAt = now))
        }
    }

    override suspend fun update(
        profile: ProfileId,
        change: (Profile) -> Profile,
    ) {
        access.write {
            profileQueries.byId(profile.value).executeAsOneOrNull()?.let { row ->
                profileQueries.save(change(row.toModel()).toRow(row.created_at, updatedAt = clock.now().value))
            }
        }
    }

    override suspend fun delete(profile: ProfileId) {
        access.write { profileQueries.delete(profile.value) }
    }
}
