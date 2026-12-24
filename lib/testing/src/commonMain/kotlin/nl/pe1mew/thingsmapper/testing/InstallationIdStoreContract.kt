// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.InstallationIdStore
import nl.pe1mew.thingsmapper.core.defaultExperimentName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What holds for the installation id on every platform (FDS §3.8, REQ-C-012). */
public abstract class InstallationIdStoreContract {
    /** Opens the store again, as after a restart. */
    protected abstract fun open(): InstallationIdStore

    @Test
    public fun theIdIsARandomUuidInSmallLetters(): TestResult =
        runTest {
            val form = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
            val id = open().get().value
            assertTrue(form.matches(id), id)
        }

    @Test
    public fun theIdStaysTheSame(): TestResult =
        runTest {
            val store = open()
            val id = store.get()
            assertEquals(listOf(id, id), listOf(store.get(), open().get()))
        }

    @Test
    public fun twoReadersAtTheFirstStartGetOneId(): TestResult =
        runTest {
            val store = open()
            val ids = List(20) { async(Dispatchers.Default) { store.get() } }.awaitAll()
            assertEquals(1, ids.distinct().size)
            assertEquals(ids.first(), open().get())
        }

    /** TC-RU-08: TTN Mapper once stored the bare `experiment_`, because it read the id before it was there. */
    @Test
    public fun theFirstExperimentIsNamedAfterTheStoredId(): TestResult =
        runTest {
            val name = defaultExperimentName(open().get())
            assertEquals("experiment_${open().get().value}", name)
            assertTrue(name.length > "experiment_".length)
        }
}
