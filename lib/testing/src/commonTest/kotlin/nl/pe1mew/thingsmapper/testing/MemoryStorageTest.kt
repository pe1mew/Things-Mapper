// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.SettingsStore

class MemorySessionStoreTest : SessionStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemoryMeasurementStoreTest : MeasurementStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemoryOutboxStoreTest : OutboxStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemorySessionRecoveryTest : SessionRecoveryContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemoryProfileStoreTest : ProfileStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemoryEventStoreTest : EventStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = test(MemoryStorage(clock).stores)
}

class MemorySettingsTest : SettingsStoreContract() {
    private val stored = mutableMapOf<String, String>()

    override fun open(): SettingsStore = MemorySettings(stored)
}
