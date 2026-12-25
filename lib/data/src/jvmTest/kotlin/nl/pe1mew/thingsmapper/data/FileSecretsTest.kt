// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import nl.pe1mew.thingsmapper.testing.SecretStoreContract
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileSecretsTest : SecretStoreContract() {
    private val folder = Files.createTempDirectory("secrets")
    private val file = folder.resolve("config/secrets.json")

    override fun open(): SecretStore = FileSecrets(file.toString())

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun onlyTheUserCanReadTheFile() =
        runTest {
            open().put(SecretRef("a"), Secret("x"))
            if ("posix" !in file.fileSystem.supportedFileAttributeViews()) return@runTest
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)))
        }

    @Test
    fun aDamagedFileHoldsNoSecret() =
        runTest {
            open().put(SecretRef("a"), Secret("x"))
            for (text in listOf("", "{", "[]", """{"a": {}}""")) {
                file.writeText(text)
                assertNull(open().get(SecretRef("a")), text)
            }
            open().put(SecretRef("a"), Secret("y"))
            assertEquals("""{"a":"y"}""", file.readText())
        }
}
