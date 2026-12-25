// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What every place for secrets does (TDS-5.4). */
public abstract class SecretStoreContract {
    private val one = SecretRef("profile.one")
    private val two = SecretRef("profile.two")

    /** Opens the store again, as after a restart. */
    protected abstract fun open(): SecretStore

    @Test
    public fun aSecretSurvivesARestart(): TestResult =
        runTest {
            val odd = Secret("a \"b\" \\ {c}\n üé€ =#")
            assertNull(open().get(one))
            open().put(one, odd)
            open().put(two, Secret(""))
            assertEquals(odd, open().get(one))
            assertEquals(Secret(""), open().get(two))
        }

    @Test
    public fun aNewValueTakesThePlaceOfTheOld(): TestResult =
        runTest {
            open().put(one, Secret("old"))
            open().put(one, Secret("new"))
            assertEquals(Secret("new"), open().get(one))
        }

    @Test
    public fun whatIsDeletedIsGone(): TestResult =
        runTest {
            open().put(one, Secret("1"))
            open().put(two, Secret("2"))
            open().delete(one)
            open().delete(one)
            assertNull(open().get(one))
            assertEquals(Secret("2"), open().get(two))
        }
}
