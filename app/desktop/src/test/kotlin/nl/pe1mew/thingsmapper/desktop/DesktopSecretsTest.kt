// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Log
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal object Quiet : Log {
    override fun log(
        level: LogLevel,
        tag: String,
        throwable: Throwable?,
        message: () -> String,
    ) = Unit
}

class DesktopSecretsTest {
    private class MemoryKeyring : Keyring {
        val stored = mutableMapOf<SecretRef, Secret>()
        var works = true

        private fun check() {
            if (!works) throw KeyringException(IllegalStateException("locked"))
        }

        override fun put(
            ref: SecretRef,
            value: Secret,
        ) {
            check()
            stored[ref] = value
        }

        override fun get(ref: SecretRef): Secret? {
            check()
            return stored[ref]
        }

        override fun delete(ref: SecretRef) {
            check()
            stored.remove(ref)
        }

        override fun close() = Unit
    }

    private val ref = SecretRef("a")
    private val keyring = MemoryKeyring()
    private val file = MemorySecrets()
    private val secrets = DesktopSecrets(keyring, file, Quiet)

    @Test
    fun theKeyringKeepsItAndTheFileDoesNot() =
        runTest {
            file.put(ref, Secret("of before there was a keyring"))
            assertEquals(Secret("of before there was a keyring"), secrets.get(ref))
            secrets.put(ref, Secret("1"))
            assertEquals(Secret("1"), secrets.get(ref))
            assertEquals(emptySet(), file.names)
            secrets.delete(ref)
            assertNull(secrets.get(ref))
        }

    /** The value of the keyring is old by then, and must not come back. */
    @Test
    fun aKeyringThatStopsWorking() =
        runTest {
            secrets.put(ref, Secret("old"))
            keyring.works = false
            assertNull(secrets.get(ref))
            secrets.put(ref, Secret("new"))
            assertEquals(Secret("new"), secrets.get(ref))
            keyring.works = true
            assertEquals(Secret("new"), secrets.get(ref))
        }

    @Test
    fun withoutAKeyring() =
        runTest {
            val secrets = DesktopSecrets(null, file, Quiet)
            assertEquals(false, secrets.hasKeyring)
            secrets.put(ref, Secret("1"))
            assertEquals(setOf("a"), file.names)
            assertEquals(Secret("1"), secrets.get(ref))
            secrets.delete(ref)
            assertNull(secrets.get(ref))
        }
}
