// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.data.db.Profile as ProfileRow

private const val BY_USER = "user"
private const val BY_APP = "app"

internal fun Profile.toRow(
    createdAt: Long,
    updatedAt: Long,
) = ProfileRow(
    id = id.value,
    name = name,
    type = type.name,
    host = host,
    port = port.toLong(),
    tls = tls.toLong(),
    insecure_ack = insecureAcknowledged.toLong(),
    ca_pem = caCertificate,
    application_id = applicationId,
    tenant_id = tenantId,
    network_name = networkName,
    device_ids = JsonArray(deviceIds.map(::JsonPrimitive)).toString(),
    all_nodes = allNodes.toLong(),
    position_modes = positionModes.toJson(),
    topic_prefix = topicPrefix,
    topic_override = topicOverride,
    username = username,
    contribute = contribute.toLong(),
    send_to_custom = sendToCustom.toLong(),
    secret_ref = secretRef?.value,
    source = BY_USER,
    created_at = createdAt,
    updated_at = updatedAt,
)

internal fun ProfileRow.toModel() =
    Profile(
        id = ProfileId(id),
        name = name,
        type = NetworkServerType.valueOf(type),
        host = host,
        port = port.toInt(),
        tls = tls != 0L,
        insecureAcknowledged = insecure_ack != 0L,
        caCertificate = ca_pem,
        applicationId = application_id,
        tenantId = tenant_id,
        username = username,
        networkName = network_name,
        deviceIds = Json.parseToJsonElement(device_ids).jsonArray.map { it.jsonPrimitive.content },
        allNodes = all_nodes != 0L,
        positionModes = positionModes(position_modes),
        topicPrefix = topic_prefix,
        topicOverride = topic_override,
        contribute = contribute != 0L,
        sendToCustom = send_to_custom != 0L,
        secretRef = secret_ref?.let(::SecretRef),
    )

private fun Map<String, NodeMode>.toJson(): String =
    buildJsonObject {
        forEach { (device, mode) ->
            putJsonObject(device) {
                put("mode", mode.mode.name)
                put("by", if (mode.setByUser) BY_USER else BY_APP)
            }
        }
    }.toString()

private fun positionModes(json: String): Map<String, NodeMode> =
    Json.parseToJsonElement(json).jsonObject.mapValues { (_, value) ->
        val mode = value.jsonObject
        NodeMode(
            mode = PositionMode.valueOf(mode.getValue("mode").jsonPrimitive.content),
            setByUser = mode.getValue("by").jsonPrimitive.content == BY_USER,
        )
    }
