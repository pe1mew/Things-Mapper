// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SecretTest {
    @Test
    fun staysOutOfTheTextOfWhatHoldsIt() {
        val token = Secret("NNSXS.EXAMPLE")
        val request =
            HttpRequest(
                url = Secret("https://example.org/EXAMPLE"),
                headers = listOf(HttpHeader("Authorization", token)),
                contentType = "text/plain",
                body = "",
            )
        assertFalse("EXAMPLE" in request.toString())
        assertEquals("NNSXS.EXAMPLE", token.reveal())
        assertEquals(Secret("NNSXS.EXAMPLE"), token)
    }
}
