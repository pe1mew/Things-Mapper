// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.testing.EventStoreContract
import nl.pe1mew.thingsmapper.testing.MeasurementStoreContract
import nl.pe1mew.thingsmapper.testing.OutboxStoreContract
import nl.pe1mew.thingsmapper.testing.ProfileStoreContract
import nl.pe1mew.thingsmapper.testing.SessionRecoveryContract
import nl.pe1mew.thingsmapper.testing.SessionStoreContract
import nl.pe1mew.thingsmapper.testing.Storage
import java.nio.file.Files

class DatabaseFileTest : DatabaseFileContract() {
    override suspend fun withDatabase(
        clock: Clock,
        test: suspend (LocalDatabase) -> Unit,
    ) = onTestDatabase(clock, test)
}

class SessionStoreTest : SessionStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class MeasurementStoreTest : MeasurementStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class OutboxStoreTest : OutboxStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class SessionRecoveryTest : SessionRecoveryContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class ProfileStoreTest : ProfileStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class EventStoreTest : EventStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

private suspend fun onTestDatabase(
    clock: Clock,
    test: suspend (LocalDatabase) -> Unit,
) {
    val folder = Files.createTempDirectory("things-mapper")
    val database = openDatabase(folder.resolve("new/test.db"), clock)
    try {
        test(database)
    } finally {
        database.close()
        folder.toFile().deleteRecursively()
    }
}
