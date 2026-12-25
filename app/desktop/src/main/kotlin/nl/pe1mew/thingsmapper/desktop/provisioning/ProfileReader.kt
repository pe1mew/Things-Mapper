// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import nl.pe1mew.thingsmapper.core.FixedValues
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.certificatesIn

/** Reads a table `[[profiles]]`; the rules for its fields are those of the form of the same type (TDS-4.4). */
internal class ProfileReader(
    private val sources: List<NetworkSourceModule>,
    private val files: SecretFiles,
    private val values: FixedValues,
) {
    /** Null when something is wrong with the profile: then the app starts without it (FDS-15.2). */
    fun read(section: Section): Profile? {
        val before = section.faults
        val name = section.required("name")
        val type = section.choice("type", types)
        if (!section.has("type")) section.report(ProblemKind.MISSING, "type")
        val form = sources.map { it.fields }.find { it.type == type }
        if (type != null && form == null) section.report(ProblemKind.NOT_IN_BUILD, "type")
        val profile = if (name == null || form == null) null else section.profile(name, form)
        // Without its form nobody can say which other keys are right
        if (profile != null) section.end()
        return profile.takeIf { section.faults == before }
    }

    private fun Section.profile(
        name: String,
        form: ProfileFieldSpec,
    ): Profile {
        val fields = Fields(this, form)
        val tls = flag("tls") ?: true
        val isAcknowledged = flag("insecure_acknowledged") ?: false
        if (!tls && !isAcknowledged) report(ProblemKind.NOT_ENCRYPTED, "tls", "insecure_acknowledged = true accepts it")
        val id = ProfileId.ofFile(name)
        val secret = secret(id, form)
        val networkName = fields.text(ProfileField.NETWORK_NAME)?.trim()
        return Profile(
            id = id,
            name = name,
            type = form.type,
            host = fields.text(ProfileField.HOST).orEmpty(),
            port = whole("port", ports) ?: if (tls) ProfileFieldSpec.MQTT_TLS_PORT else ProfileFieldSpec.MQTT_PORT,
            tls = tls,
            insecureAcknowledged = isAcknowledged,
            caCertificate = certificate(),
            applicationId = fields.text(ProfileField.APPLICATION_ID),
            tenantId = fields.text(ProfileField.TENANT_ID),
            username = fields.text(ProfileField.USERNAME),
            networkName = networkName,
            deviceIds = fields.texts(ProfileField.DEVICE_IDS),
            allNodes = flag("all_nodes") ?: false,
            positionModes = modes(),
            topicPrefix = fields.text(ProfileField.TOPIC_PREFIX),
            topicOverride = fields.text(ProfileField.TOPIC_OVERRIDE),
            contribute = contributes(form[ProfileField.NETWORK_NAME] == null || networkName != null),
            sendToCustom = flag("send_to_custom") ?: true,
            secretRef = secret,
        )
    }

    private fun Section.secret(
        id: ProfileId,
        form: ProfileFieldSpec,
    ): SecretRef? {
        val name = if (form.type == NetworkServerType.TTS_V3) "api_key" else "password"
        val before = faults
        val secret = files.secret(this, name)
        val isMissing = secret == null && faults == before && form[ProfileField.SECRET]?.required == true
        if (isMissing) report(ProblemKind.MISSING, "${name}_file")
        return secret?.let { SecretRef(id.value).also { ref -> values[ref] = it } }
    }

    /** Without the name of its network a ChirpStack profile cannot contribute (FDS-1.3). */
    private fun Section.contributes(isPossible: Boolean): Boolean {
        val isAsked = flag("contribute")
        if (isAsked == true && !isPossible) report(ProblemKind.MISSING, "network_name", "contribute needs it")
        return isAsked ?: isPossible
    }

    private fun Section.certificate(): String? {
        val text = files.text(this, "ca_file")
        val certificates = text?.let(::certificatesIn)
        if (text != null && certificates == null) {
            report(ProblemKind.WRONG_VALUE, "ca_file", "no certificate in PEM")
        }
        return certificates
    }

    private fun Section.modes(): Map<String, NodeMode> {
        val modes = table("position_modes") ?: return emptyMap()
        val choices = mapOf("app" to PositionMode.APP, "node" to PositionMode.NODE)
        return modes.keys
            .mapNotNull { node -> modes.choice(node, choices)?.let { node to NodeMode(it, setByUser = true) } }
            .toMap()
    }

    private companion object {
        val types = NetworkServerType.entries.associateBy { it.name.lowercase() }
        val ports = 1..65535
    }
}

/** The texts of a profile, each judged as the form does; what the form does not have stays unknown. */
private class Fields(
    private val section: Section,
    private val form: ProfileFieldSpec,
) {
    fun text(field: ProfileField): String? {
        val rule = form[field] ?: return null
        val key = field.name.lowercase()
        // Written as "" it is empty, left out it is what the form starts with
        val text = section.text(key) ?: rule.default
        val problem = rule.problem(text)?.takeIf { it.blocks }
        when {
            problem == null -> Unit
            section.has(key) -> section.report(ProblemKind.WRONG_VALUE, key, problem.name)
            else -> section.report(ProblemKind.MISSING, key)
        }
        return text.ifBlank { null }
    }

    fun texts(field: ProfileField): List<String> {
        val rule = form[field] ?: return emptyList()
        val key = field.name.lowercase()
        val texts = section.texts(key)
        texts.filter { it.isBlank() || rule.problem(it)?.blocks == true }.forEach {
            section.report(ProblemKind.WRONG_VALUE, key, it)
        }
        return texts
    }
}
