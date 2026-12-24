// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** What an answer means, by the table of FDS-10.2 (REQ-F-174). */
public object SuccessRule {
    private val success = 200..299
    private val redirects = 300..399
    private val clientErrors = 400..499
    private val notFound = setOf(404, 405, 410)
    private val refused = setOf(401, 403)
    private const val TOO_MANY = 429

    /** Whether the target [alwaysConfirms] a measurement with `success: true`, as ttnmapper.org does. */
    public fun classify(
        answer: HttpAnswer,
        alwaysConfirms: Boolean,
    ): UploadResult =
        when (answer) {
            is HttpAnswer.NoAnswer -> UploadResult.Retry
            is HttpAnswer.Response -> classify(answer, alwaysConfirms)
        }

    private fun classify(
        answer: HttpAnswer.Response,
        alwaysConfirms: Boolean,
    ): UploadResult =
        when (answer.status) {
            in success -> if (answer.isWebPage()) UploadResult.UnexpectedAnswer else confirmed(answer, alwaysConfirms)
            in redirects -> UploadResult.UnexpectedAnswer
            in notFound -> UploadResult.EndpointNotFound
            in refused -> UploadResult.AccessRefused
            TOO_MANY -> UploadResult.Retry
            in clientErrors -> UploadResult.Rejected(answer.json()?.message())
            else -> UploadResult.Retry
        }

    private fun confirmed(
        answer: HttpAnswer.Response,
        alwaysConfirms: Boolean,
    ): UploadResult {
        val json = answer.json()
        return when ((json?.get("success") as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull) {
            true -> UploadResult.Done
            false -> UploadResult.Rejected(json.message())
            null -> if (alwaysConfirms) UploadResult.UnexpectedAnswer else UploadResult.Done
        }
    }

    private fun HttpAnswer.Response.isWebPage() =
        contentType?.substringBefore(';')?.trim().equals("text/html", ignoreCase = true)

    private fun HttpAnswer.Response.json(): JsonObject? =
        try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: SerializationException) {
            null
        }

    private fun JsonObject.message(): String? = (get("message") as? JsonPrimitive)?.takeIf { it.isString }?.content
}
