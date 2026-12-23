// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.ProfileField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class TtsProfileFieldsTest {
    private fun problem(
        field: ProfileField,
        text: String,
    ) = checkNotNull(ttsV3Fields[field]).problem(text)

    /** TC-PR-13; the key is made up. */
    @Test
    fun saysHowAKeyDiffersFromTheKnownForm() {
        val id = "A".repeat(39)
        val secret = "2".repeat(52)
        val expected =
            mapOf(
                "NNSXS.$id.$secret" to null,
                "NNSXS. $id.$secret" to FieldProblem.KEY_WITH_SPACE,
                "NNSXS$id.$secret" to FieldProblem.KEY_DOTS,
                "NNSXS.$id$secret" to FieldProblem.KEY_DOTS,
                "NNSXS.${id.lowercase()}.$secret" to FieldProblem.KEY_CHARACTERS,
                "NNSXS.$id.${secret.drop(1)}" to FieldProblem.KEY_LENGTH,
                "NNSXS.$id.${secret}2" to FieldProblem.KEY_LENGTH,
                "$id.$secret" to FieldProblem.KEY_PREFIX,
                "" to FieldProblem.EMPTY,
            )
        expected.forEach { (key, problem) -> assertEquals(problem, problem(ProfileField.SECRET, key), key) }
        // The form is not guaranteed, so the user may still save it
        (expected.values - FieldProblem.EMPTY).filterNotNull().forEach { assertFalse(it.blocks, "$it") }
    }

    /** TC-PR-04. */
    @Test
    fun checksIds() {
        listOf("abc", "my-app-1", "a1b").forEach { assertNull(problem(ProfileField.APPLICATION_ID, it), it) }
        listOf("ab", "My-app", "a--b", "-abc", "abc-", "a_bc").forEach {
            assertEquals(FieldProblem.ID_FORMAT, problem(ProfileField.DEVICE_IDS, it), it)
        }
        assertNull(problem(ProfileField.TENANT_ID, ""))
    }

    /** TC-PR-15. */
    @Test
    fun aPastedUsernameFillsApplicationAndTenant() {
        assertEquals(
            mapOf(ProfileField.APPLICATION_ID to "my-app", ProfileField.TENANT_ID to "acme"),
            ttsV3Fields.pasted(ProfileField.APPLICATION_ID, " my-app@acme\n"),
        )
        assertEquals(mapOf(ProfileField.HOST to "a@b"), ttsV3Fields.pasted(ProfileField.HOST, "a@b"))
    }
}
