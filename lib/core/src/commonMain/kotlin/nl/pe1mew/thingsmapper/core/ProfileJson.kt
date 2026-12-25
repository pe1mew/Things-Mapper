// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What a file or a QR code turned out to hold (FDS-1.5). */
public sealed interface ProfileReading {
    /** Not stored yet. */
    public data class Found(
        /** With an id of its own. The user has not accepted yet that it does without encryption, if it does. */
        val profile: Profile,
        val secret: Secret?,
    ) : ProfileReading

    public data object NoProfile : ProfileReading

    /** Of a later version of the app, with members that this one does not know. */
    public data object Newer : ProfileReading

    /** For a kind of network server that this build has no module for. */
    public data class NotInBuild(
        val type: String,
    ) : ProfileReading

    /** These members are missing or cannot be right. */
    public data class Wrong(
        val members: List<String>,
    ) : ProfileReading
}

/** The JSON of FDS §3.7. Nothing in it tells which installation has written it (REQ-C-012). */
internal class ProfileJson(
    private val forms: List<ProfileFieldSpec>,
) {
    /** On one line when [isCompact], for a QR code. It has the [secret] only when the user wants that. */
    fun write(
        profile: Profile,
        secret: Secret?,
        isCompact: Boolean,
    ): String {
        val form = forms.find { it.type == profile.type }
        val members = mutableMapOf(VERSION to JsonPrimitive(1), "name" to JsonPrimitive(profile.name))
        members["type"] = JsonPrimitive(profile.type.member)
        members["host"] = JsonPrimitive(profile.host)
        members["port"] = JsonPrimitive(profile.port)
        members["tls"] = JsonPrimitive(profile.tls)
        val all = members + texts(profile, form) + choices(profile) + listOfNotNull(secret?.let { SECRET to json(it) })
        return (if (isCompact) Json else pretty).encodeToString(JsonObject(all))
    }

    private fun json(secret: Secret) = JsonPrimitive(secret.reveal())

    private fun texts(
        profile: Profile,
        form: ProfileFieldSpec?,
    ): Map<String, JsonPrimitive> =
        buildMap {
            for (field in texts) {
                val text = profile.text(field)
                val start = form?.get(field)?.default.orEmpty()
                when {
                    text.isNotEmpty() -> put(field.member, JsonPrimitive(text))

                    // Left out it would become what the form starts with
                    start.isNotEmpty() -> put(field.member, JsonNull)
                }
            }
            profile.caCertificate?.let { put(ProfileField.CA_CERTIFICATE.member, JsonPrimitive(it)) }
        }

    private fun choices(profile: Profile) =
        mapOf(
            ProfileField.DEVICE_IDS.member to JsonArray(profile.deviceIds.map(::JsonPrimitive)),
            MODES to
                JsonObject(
                    profile.positionModes.mapValues {
                        JsonPrimitive(
                            it.value.mode.name
                                .lowercase(),
                        )
                    },
                ),
            "all_nodes" to JsonPrimitive(profile.allNodes),
            "contribute" to JsonPrimitive(profile.contribute),
            "send_to_custom" to JsonPrimitive(profile.sendToCustom),
        )

    /** Anybody can have made the [text]: nothing in it is believed before the form has judged it. */
    fun read(text: String): ProfileReading {
        val json = text.takeIf { it.length <= MOST_CHARACTERS }?.removePrefix(BYTE_ORDER_MARK)?.let(::jsonObject)
        val members = JsonFields(json ?: JsonObject(emptyMap()))
        val version = members.int(VERSION) ?: 0
        val type = members.text("type")
        val form = forms.find { it.type.member == type }
        return when {
            version < 1 -> ProfileReading.NoProfile
            version > 1 -> ProfileReading.Newer
            type == null -> ProfileReading.Wrong(listOf("type"))
            form == null -> ProfileReading.NotInBuild(type.take(LONGEST_TYPE))
            else -> Members(members, form).read()
        }
    }

    internal companion object {
        const val VERSION = "thingsmapper_profile"
        const val SECRET = "secret"
        const val MODES = "position_modes"
        const val MOST_CHARACTERS = 65_536
        private const val LONGEST_TYPE = 40
        private const val BYTE_ORDER_MARK = "\uFEFF"
        private val pretty = Json { prettyPrint = true }

        val texts =
            listOf(
                ProfileField.APPLICATION_ID,
                ProfileField.TENANT_ID,
                ProfileField.USERNAME,
                ProfileField.NETWORK_NAME,
                ProfileField.TOPIC_PREFIX,
                ProfileField.TOPIC_OVERRIDE,
            )
    }
}

private val ProfileField.member get() = name.lowercase()

private val NetworkServerType.member get() = name.lowercase()

/** The members of one profile, each judged as the [form] judges what is typed in it. */
private class Members(
    private val json: JsonFields,
    private val form: ProfileFieldSpec,
) {
    private val wrong = mutableListOf<String>()

    @OptIn(ExperimentalUuidApi::class)
    fun read(): ProfileReading {
        val tls = flag("tls")
        val host = text(ProfileField.HOST).orEmpty()
        val texts = ProfileJson.texts.associateWith { text(it).orEmpty() }
        val nodes = nodes()
        val new =
            Profile(
                id = ProfileId(Uuid.random().toString()),
                name = line("name").orEmpty().ifEmpty { host },
                type = form.type,
                host = host,
                port = json.value("port") { it.toIntOrNull()?.takeIf { port -> port in ports } } ?: usualPort(tls),
                tls = tls,
                caCertificate = authority(),
                deviceIds = nodes,
                allNodes = flag("all_nodes", usual = false),
                positionModes = modes(),
                sendToCustom = flag("send_to_custom"),
            ).with(texts)
        val contributes = flag("contribute") && (form[ProfileField.NETWORK_NAME] == null || new.networkName != null)
        val secret = json.text(ProfileJson.SECRET)?.takeIf { it.isNotBlank() }?.let(::Secret)
        val all = (wrong + json.malformed).distinct()
        return if (all.isEmpty()) {
            ProfileReading.Found(new.copy(contribute = contributes), secret)
        } else {
            ProfileReading.Wrong(all)
        }
    }

    private fun flag(
        name: String,
        usual: Boolean = true,
    ) = json.value(name, String::toBooleanStrictOrNull) ?: usual

    /** Null as well when the kind of server has no such [field]. */
    private fun text(field: ProfileField): String? {
        val rule = form[field] ?: return null
        val text = line(field.member) ?: if (field.member in json.names) "" else rule.default
        if (rule.problem(text)?.blocks == true) wrong += field.member
        return text
    }

    /** A line break in a name could make one line of a screen look like two. */
    private fun line(name: String): String? {
        val text = json.text(name)?.trim()
        if (text?.any(Char::isISOControl) == true) wrong += name
        return text
    }

    private fun nodes(): List<String> {
        val member = ProfileField.DEVICE_IDS.member
        val value = json.element(member)
        val nodes = (value as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.content.orEmpty() }
        val isList = value == null || value is JsonArray
        if (!isList || !nodes.all(::isNode)) wrong += member
        return nodes.distinctBy { it.lowercase() }
    }

    private fun isNode(name: String) = name.isNotBlank() && form[ProfileField.DEVICE_IDS]?.problem(name)?.blocks != true

    private fun modes(): Map<String, NodeMode> {
        val modes = json.element(ProfileJson.MODES) ?: return emptyMap()
        val read =
            (modes as? JsonObject).orEmpty().mapValues { (_, mode) ->
                PositionMode.entries.find { it.name.lowercase() == (mode as? JsonPrimitive)?.content }
            }
        if (modes !is JsonObject || null in read.values || !read.keys.all(::isNode)) wrong += ProfileJson.MODES
        return read.mapNotNull { (node, mode) -> mode?.let { node to NodeMode(it, setByUser = true) } }.toMap()
    }

    private fun authority(): String? {
        val member = ProfileField.CA_CERTIFICATE.member
        val text = json.text(member)
        val certificates = text?.let(::certificatesIn)
        if (text != null && certificates == null) wrong += member
        return certificates
    }

    private companion object {
        val ports = 1..65535
    }
}
