// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** The fields of a profile that a form can ask for; the user interface holds their texts. */
public enum class ProfileField {
    HOST,
    PORT,
    TLS,
    CA_CERTIFICATE,

    /** API key or password. */
    SECRET,
    USERNAME,
    APPLICATION_ID,
    TENANT_ID,
    DEVICE_IDS,
    NETWORK_NAME,
    TOPIC_PREFIX,
    TOPIC_OVERRIDE,
}

/** What is wrong with the text in a field. With [blocks] false the user may still save (FDS-1.2). */
public enum class FieldProblem(
    public val blocks: Boolean = true,
) {
    EMPTY,
    HOST_FORMAT,
    ID_FORMAT,
    UUID_FORMAT,
    EUI_FORMAT,
    PORT_FORMAT,
    KEY_WITH_SPACE(blocks = false),
    KEY_PREFIX(blocks = false),
    KEY_DOTS(blocks = false),
    KEY_CHARACTERS(blocks = false),
    KEY_LENGTH(blocks = false),
}

public data class ProfileFieldRule(
    val field: ProfileField,
    /** [DetailLevel.ALL] stands under *More options*. */
    val level: DetailLevel,
    val required: Boolean = false,
    val default: String = "",
    val presets: List<String> = emptyList(),
    /** Judges a text that is not empty. */
    val check: (String) -> FieldProblem? = { null },
) {
    /** Judges one value; a field with several values, such as the devices, asks for each. */
    public fun problem(text: String): FieldProblem? =
        when {
            text.isNotBlank() -> check(text)
            required -> FieldProblem.EMPTY
            else -> null
        }
}

/**
 * The form of a profile type, in the order in which it asks (TDS-4.4). The user interface draws any
 * such form, so that a new network server needs no new screen.
 */
public class ProfileFieldSpec(
    public val type: NetworkServerType,
    public val fields: List<ProfileFieldRule>,
    private val paste: (ProfileField, String) -> Map<ProfileField, String>? = { _, _ -> null },
) {
    public operator fun get(field: ProfileField): ProfileFieldRule? = fields.firstOrNull { it.field == field }

    /** What a pasted [text] fills in; most texts fill only the [field] itself. */
    public fun pasted(
        field: ProfileField,
        text: String,
    ): Map<ProfileField, String> = paste(field, text) ?: mapOf(field to text)

    public companion object {
        public const val MQTT_PORT: Int = 1883
        public const val MQTT_TLS_PORT: Int = 8883

        private val ports = 1..65535
        private val hostName = Regex("""[A-Za-z0-9](?:[A-Za-z0-9.-]*[A-Za-z0-9])?|\[[0-9A-Fa-f:.]+]""")

        /** A name or an address, without scheme, port or path. */
        public fun checkHost(text: String): FieldProblem? =
            FieldProblem.HOST_FORMAT.takeUnless { hostName.matches(text) && ".." !in text }

        public fun checkPort(text: String): FieldProblem? =
            FieldProblem.PORT_FORMAT.takeUnless { text.toIntOrNull() in ports }
    }
}
