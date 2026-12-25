// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.JsonFields
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.KeyLookup
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.jsonObject
import kotlin.time.Duration.Companion.seconds

/**
 * Asks the Identity Server of The Things Stack what a key is for (ADR-0011 D1). Names and rights are those of
 * `lorawan-stack` `8647e9f5aa`: `AuthInfoResponse` in `identityserver.proto` and `Implied` in `rights.go`.
 */
public class TtsKeyLookup(
    private val http: HttpPort,
) : KeyLookup {
    override suspend fun ask(
        host: String,
        key: Secret,
    ): KeyAnswer {
        val login = HttpHeader("Authorization", Secret("Bearer ${key.reveal()}"))
        val answer = withTimeoutOrNull(PATIENCE) { http.get(Secret("https://$host/api/v3/auth_info"), listOf(login)) }
        val response = answer as? HttpAnswer.Response
        val json = response?.body?.let(::jsonObject)?.let(::JsonFields)
        return when {
            response == null -> KeyAnswer.NoAnswer
            response.status == UNAUTHENTICATED -> if (json.saysExpired()) KeyAnswer.Expired else KeyAnswer.Unknown
            response.status == OK && json != null -> owner(json, host)
            else -> KeyAnswer.NoAnswer
        }
    }

    private fun JsonFields?.saysExpired() =
        this?.children("details").orEmpty().any { it.text("name") == "api_key_expired" }

    private fun owner(
        json: JsonFields,
        host: String,
    ): KeyAnswer {
        val access = json.child("api_key")
        val application = access.child("entity_ids").child("application_ids").text("application_id")
        return when {
            application != null -> {
                val rights = (access.child("api_key").element("rights") as? JsonArray).orEmpty().map { it.name() }
                val tenant = tenantOf(host)?.let { mapOf(ProfileField.TENANT_ID to it) }.orEmpty()
                KeyAnswer.Application(
                    mapOf(ProfileField.APPLICATION_ID to application) + tenant,
                    canReadUplinks = rights.any { it in reading },
                )
            }

            owners.any { it in json } -> {
                KeyAnswer.OtherOwner
            }

            // Such as the page of a network that asks to log in
            else -> {
                KeyAnswer.NoAnswer
            }
        }
    }

    private fun JsonElement.name() = (this as? JsonPrimitive)?.content

    private companion object {
        val PATIENCE = 10.seconds
        const val OK = 200
        const val UNAUTHENTICATED = 401
        val owners = listOf("api_key", "oauth_access_token", "user_session", "gateway_token")

        /** The right itself, and those that include it. */
        val reading =
            setOf(
                "RIGHT_APPLICATION_TRAFFIC_READ",
                "RIGHT_APPLICATION_LINK",
                "RIGHT_APPLICATION_ALL",
                "RIGHT_ALL",
            )

        private const val NETWORK = ".cloud.thethings.network"
        private const val CLOUD = ".cloud.thethings.industries"

        /** Null when the name of the host does not tell: such a server may have one tenant or none. */
        fun tenantOf(host: String): String? {
            val name = host.lowercase()
            return when {
                name.endsWith(NETWORK) -> {
                    "ttn"
                }

                // Such as my-tenant.eu1.cloud.thethings.industries
                name.endsWith(CLOUD) -> {
                    name
                        .removeSuffix(CLOUD)
                        .split('.')
                        .takeIf { it.size == 2 }
                        ?.first()
                }

                else -> {
                    null
                }
            }
        }
    }
}
