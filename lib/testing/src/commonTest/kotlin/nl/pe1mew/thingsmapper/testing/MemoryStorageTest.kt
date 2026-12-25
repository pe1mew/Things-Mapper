// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals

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

    /** As the upload workers do, which run on other threads than the test. */
    @Test
    fun aSettingCanBeReadWhileAnotherIsSet() =
        runTest {
            val settings = open()
            val keys = (1..KEYS).map { SettingKey.number("key.$it", DetailLevel.BASIC, default = 0) }
            withContext(Dispatchers.Default) {
                launch { keys.forEach { settings.observe(it) } }
                launch { keys.forEach { settings.set(it, 1) } }
            }
            assertEquals(KEYS, keys.sumOf { settings.observe(it).value })
        }

    private companion object {
        const val KEYS = 1000
    }
}
