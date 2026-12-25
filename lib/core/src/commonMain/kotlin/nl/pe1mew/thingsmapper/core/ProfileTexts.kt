// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** What the form shows in a [field]; empty for one that holds no text. */
public fun Profile.text(field: ProfileField): String =
    when (field) {
        ProfileField.HOST -> host
        ProfileField.PORT -> port.toString()
        ProfileField.USERNAME -> username
        ProfileField.APPLICATION_ID -> applicationId
        ProfileField.TENANT_ID -> tenantId
        ProfileField.NETWORK_NAME -> networkName
        ProfileField.TOPIC_PREFIX -> topicPrefix
        ProfileField.TOPIC_OVERRIDE -> topicOverride
        ProfileField.TLS, ProfileField.CA_CERTIFICATE, ProfileField.SECRET, ProfileField.DEVICE_IDS -> null
    }.orEmpty()

/** With what was typed in the form; a field that is not in [texts] stays as it is. */
public fun Profile.with(texts: Map<ProfileField, String>): Profile {
    fun of(
        field: ProfileField,
        now: String?,
    ) = if (field in texts) texts.getValue(field).trim().ifEmpty { null } else now
    return copy(
        host = of(ProfileField.HOST, host).orEmpty(),
        port = of(ProfileField.PORT, null)?.toIntOrNull() ?: if (ProfileField.PORT in texts) usualPort(tls) else port,
        username = of(ProfileField.USERNAME, username),
        applicationId = of(ProfileField.APPLICATION_ID, applicationId),
        tenantId = of(ProfileField.TENANT_ID, tenantId),
        networkName = of(ProfileField.NETWORK_NAME, networkName),
        topicPrefix = of(ProfileField.TOPIC_PREFIX, topicPrefix),
        topicOverride = of(ProfileField.TOPIC_OVERRIDE, topicOverride),
    )
}

/** The port that a server listens on when nobody has chosen another. */
public fun usualPort(tls: Boolean): Int = if (tls) ProfileFieldSpec.MQTT_TLS_PORT else ProfileFieldSpec.MQTT_PORT
