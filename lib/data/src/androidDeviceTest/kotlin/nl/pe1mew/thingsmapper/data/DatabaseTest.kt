// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.testing.EventStoreContract
import nl.pe1mew.thingsmapper.testing.MeasurementStoreContract
import nl.pe1mew.thingsmapper.testing.OutboxStoreContract
import nl.pe1mew.thingsmapper.testing.ProfileStoreContract
import nl.pe1mew.thingsmapper.testing.SessionRecoveryContract
import nl.pe1mew.thingsmapper.testing.SessionStoreContract
import nl.pe1mew.thingsmapper.testing.Storage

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
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.deleteDatabase("test.db")
    val database = openDatabase(context, clock, "test.db")
    try {
        test(database)
    } finally {
        database.close()
        context.deleteDatabase("test.db")
    }
}
