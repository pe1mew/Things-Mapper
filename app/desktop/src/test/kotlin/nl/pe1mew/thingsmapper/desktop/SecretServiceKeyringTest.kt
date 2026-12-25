// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.SecretStoreContract
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** TC-LB-03 for the keyring; Linux only. */
class SecretServiceContractTest : SecretStoreContract() {
    private val keyring = PrivateKeyring().apply { startUnlocked() }
    private val file = MemorySecrets()

    override fun open(): SecretStore = DesktopSecrets(keyring.open(), file, Quiet)

    @AfterTest
    fun clean() {
        keyring.close()
        assertEquals(emptySet(), file.names, "kept in the file")
    }
}

class SecretServiceKeyringTest {
    /** On a device that signs in without a password nobody can answer the question of the keyring. */
    @Test
    fun aLockedKeyringIsNotUsed() =
        PrivateKeyring().use {
            it.startUnlocked()
            it.open().put(SecretRef("one"), Secret("1"))
            assertNotNull(SecretServiceKeyring.open(it.address)).close()
            it.startLocked()
            assertNull(SecretServiceKeyring.open(it.address))
        }

    @Test
    fun withoutAKeyring() = PrivateKeyring().use { assertNull(SecretServiceKeyring.open(it.address)) }

    @Test
    fun withoutABus() = assertNull(SecretServiceKeyring.open("unix:path=/nonexistent/bus"))
}
