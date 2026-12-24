// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-UP-20: the table of FDS-10.2. */
class SuccessRuleTest {
    private fun both(answer: HttpAnswer) =
        SuccessRule.classify(answer, alwaysConfirms = true) to SuccessRule.classify(answer, alwaysConfirms = false)

    private fun assertBoth(
        expected: UploadResult,
        answer: HttpAnswer,
    ) = assertEquals(expected to expected, both(answer), "$answer")

    @Test
    fun theStatusSaysMostOfIt() {
        assertBoth(UploadResult.Retry, HttpAnswer.NoAnswer("timeout"))
        listOf(500, 502, 503, 504, 599, 429).forEach { assertBoth(UploadResult.Retry, uploadAnswer(it)) }
        listOf(301, 302, 307, 308).forEach { assertBoth(UploadResult.UnexpectedAnswer, uploadAnswer(it)) }
        listOf(404, 405, 410).forEach { assertBoth(UploadResult.EndpointNotFound, uploadAnswer(it)) }
        listOf(401, 403).forEach { assertBoth(UploadResult.AccessRefused, uploadAnswer(it)) }
        listOf(400, 413, 422).forEach { assertBoth(UploadResult.Rejected(null), uploadAnswer(it)) }
        assertBoth(UploadResult.Rejected("bad"), uploadAnswer(422, """{"message":"bad"}"""))
    }

    @Test
    fun theBodyConfirms() {
        assertBoth(
            UploadResult.Done,
            uploadAnswer(200, """{"success":true,"message":"New packet accepted into queue"}"""),
        )
        assertBoth(UploadResult.Rejected("x"), uploadAnswer(200, """{"success":false,"message":"x"}"""))
        assertBoth(UploadResult.Rejected(null), uploadAnswer(201, """{"success":false}"""))
        // The type is not always right
        assertBoth(UploadResult.Done, uploadAnswer(200, """{"success":true}""", contentType = null))
    }

    @Test
    fun onlyAnEndpointOfTheUserMayAnswerWithAnythingElse() {
        val other = UploadResult.UnexpectedAnswer to UploadResult.Done
        listOf("", "OK", "{}", "[true]", """{"success":"true"}""", """{"ok":true}""", "{", "null").forEach {
            assertEquals(other, both(uploadAnswer(200, it)), it)
        }
        assertEquals(other, both(uploadAnswer(204, contentType = null)))
    }

    @Test
    fun aWebPageIsNoAnswer() {
        listOf("text/html", "text/html; charset=utf-8", "Text/HTML ;x").forEach {
            assertBoth(UploadResult.UnexpectedAnswer, uploadAnswer(200, """{"success":true}""", it))
        }
    }
}
