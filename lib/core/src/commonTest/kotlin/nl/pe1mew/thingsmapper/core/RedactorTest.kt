// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import kotlin.test.Test
import kotlin.test.assertEquals

class RedactorTest {
    private val redactor = Redactor()

    private fun assertClean(
        expected: String,
        text: String,
    ) = assertEquals(expected, redactor.clean(text))

    @Test
    fun fieldsAndHeaders() {
        assertClean("Authorization: Bearer ***", "Authorization: Bearer abc.def")
        assertClean("password=*** host=x", "password=hunter2 host=x")
        assertClean("api_key: ***, next", "api_key: abc, next")
        assertClean("Things-Mapper-Stream: ***", "Things-Mapper-Stream: abc")
        assertClean("""{"api-key": "***"}""", """{"api-key": "abc"}""")
        assertClean("no secret here", "no secret here")
    }

    @Test
    fun keysOfTheThingsStack() {
        assertClean("refused (***)", "refused (NNSXS.ABC.DEF)")
        assertClean("half ***, then", "half nnsxsABC, then")
    }

    @Test
    fun everySecretThatWasUsed() =
        runTest {
            val store = redactor.watch(MemorySecrets())
            store.put(SecretRef("a"), Secret("hunter2"))
            assertClean("login *** failed for ***-x", "login hunter2 failed for hunter2-x")
            val stored = MemorySecrets().also { it.put(SecretRef("a"), Secret("correct horse")) }
            assertClean("correct horse", "correct horse")
            redactor.watch(stored).get(SecretRef("a"))
            assertClean("***", "correct horse")
        }

    @Test
    fun ofAnAddressOnlyThePartBehindTheHost() {
        redactor.remember(Secret("https://example.org/in/abc?x=1"))
        redactor.remember(Secret("https://example.com"))
        assertClean("no answer from https://example.org***", "no answer from https://example.org/in/abc?x=1")
        assertClean("https://example.com", "https://example.com")
    }

    @Test
    fun theLongestFirstAndNothingShort() {
        redactor.remember(Secret("abcd"))
        redactor.remember(Secret("abcdefgh"))
        redactor.remember(Secret("on"))
        assertClean("*** on ***", "abcdefgh on abcd")
    }
}
