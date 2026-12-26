// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import nl.pe1mew.thingsmapper.testing.SecretStoreContract
import java.io.File
import java.security.KeyStore
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** TC-LB-03 for the Keystore of Android, and TC-DS-02: nothing of a secret can be read in the file. */
class KeystoreSecretsTest : SecretStoreContract() {
    private val file = File(ApplicationProvider.getApplicationContext<Context>().noBackupFilesDir, "test-secrets.json")
    private val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private val key = SecretRef("key")
    private val other = SecretRef("other")

    override fun open(): SecretStore = KeystoreSecrets(file.path, ALIAS)

    @AfterTest
    fun clean() {
        file.delete()
        keys.deleteEntry(ALIAS)
    }

    private fun texts() =
        Json.parseToJsonElement(file.readText()).jsonObject.mapValues { it.value.jsonPrimitive.content }

    @Test
    fun theFileHoldsNothingThatCanBeRead() =
        runTest {
            open().put(key, Secret("hunter2-hunter2"))
            assertFalse("hunter2" in file.readText())
            assertFalse("hunter2" in Base64.decode(texts().getValue("key"), Base64.NO_WRAP).decodeToString())
        }

    @Test
    fun theSameSecretLooksDifferentEveryTime() =
        runTest {
            open().put(key, Secret("same"))
            open().put(other, Secret("same"))
            assertNotEquals(texts().getValue("key"), texts().getValue("other"))
        }

    /** As when the file reached another phone, whose Keystore never had the key. */
    @Test
    fun withoutItsKeyASecretIsNotThere() =
        runTest {
            open().put(key, Secret("lost"))
            keys.deleteEntry(ALIAS)
            assertNull(open().get(key))
            open().put(other, Secret("new"))
            assertNull(open().get(key))
            assertEquals(Secret("new"), open().get(other))
        }

    @Test
    fun aDamagedTextOpensNothing() =
        runTest {
            open().put(key, Secret("whole"))
            val whole = texts().getValue("key")
            val changed = whole.replaceRange(20, 21, if (whole[20] == 'A') "B" else "A")
            for (text in listOf("", "AAAA", "no base 64!", whole.dropLast(4), changed)) {
                file.writeText("""{"key":"$text"}""")
                assertNull(open().get(key), text)
            }
        }

    @Test
    fun aTextUnderTheNameOfAnotherSecretOpensNothing() =
        runTest {
            open().put(key, Secret("mine"))
            file.writeText("""{"other":"${texts().getValue("key")}"}""")
            assertNull(open().get(other))
        }

    private companion object {
        const val ALIAS = "test-secrets"
    }
}
