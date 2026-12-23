// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

public enum class NetworkServerType {
    TTS_V3,
    CHIRPSTACK_V4,
    TTS_V3_PROXY,
    CHIRPSTACK_V4_PROXY,
}

/** A connection to a network server and what is done with its uplinks; holds no secret itself. */
public data class Profile(
    val id: ProfileId,
    val name: String,
    val type: NetworkServerType,
    val host: String,
    val port: Int,
    val tls: Boolean = true,
    val insecureAcknowledged: Boolean = false,
    /** PEM text of a certificate authority of the user. */
    val caCertificate: String? = null,
    val applicationId: String? = null,
    val tenantId: String? = null,
    val username: String? = null,
    val networkName: String? = null,
    val deviceIds: List<String> = emptyList(),
    val allNodes: Boolean = false,
    /** A device that is absent has no mode yet. */
    val positionModes: Map<String, NodeMode> = emptyMap(),
    val topicPrefix: String? = null,
    val topicOverride: String? = null,
    val contribute: Boolean = true,
    val sendToCustom: Boolean = true,
    val secretRef: SecretRef? = null,
)
