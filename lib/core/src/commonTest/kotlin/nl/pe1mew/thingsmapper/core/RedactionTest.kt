// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class RedactionTest {
    private fun masked(
        text: String,
        expected: String,
    ) = assertEquals(expected, Redaction.json(text))

    @Test
    fun masksTheWholeValueOfASecretMember() {
        masked("""{"api_key":"abc","f_cnt":1}""", """{"api_key":"***","f_cnt":1}""")
        masked("""{"PassWord" : "a\"b,c", "x":2}""", """{"PassWord" : "***", "x":2}""")
        masked("""{"app_s_key":{"key":"A","list":["}",1]},"x":2}""", """{"app_s_key":"***","x":2}""")
        masked("""{"tokens":[1,[2]],"x":[{"secret":5}]}""", """{"tokens":"***","x":[{"secret":"***"}]}""")
    }

    @Test
    fun masksWhatIsCutOff() {
        masked("""{"token":"abc""", """{"token":"***"""")
        masked("""{"token":{"a":[1,""", """{"token":"***"""")
        masked("""{"token":""", """{"token":""")
        masked("""{"token":12""", """{"token":"***"""")
        masked("""{"tok""", """{"tok""")
    }

    @Test
    fun masksApiKeysAnywhere() {
        masked("key NNSXS.ABC.DEF failed", "key *** failed")
        masked("""{"note":"NNSXS.ABC","n":"token"}""", """{"note":"***","n":"token"}""")
    }

    @Test
    fun aSampleIsMaskedBeforeItIsCutOff() {
        fun sample(text: String) = RawMessage(null, text.encodeToByteArray(), start).error(ParseError.NO_DEVICE).sample
        // Cut off first, this would end in the middle of the password
        val sample = sample("""{"x":"${"a".repeat(4060)}","password":"bcdefghijklmnopqrstuvwxyz"}""")
        assertFalse("bcdef" in sample)
        assertEquals(4096, sample("x".repeat(100_000)).length)
    }
}
