// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec

private val id = Regex("[a-z0-9](?:-?[a-z0-9]){2,}")
private val username = Regex("""\s*($id)@($id)\s*""")

private const val KEY_PREFIX = "NNSXS"
private const val KEY_PARTS = 3
private const val KEY_ID_LENGTH = 39
private const val KEY_SECRET_LENGTH = 52
private val keyPart = Regex("[A-Z2-7]*")

/** The form of a The Things Stack profile (FDS-1.2). It asks for the key right after the host (ADR-0011 D1). */
public val ttsV3Fields: ProfileFieldSpec =
    ProfileFieldSpec(
        type = NetworkServerType.TTS_V3,
        fields =
            listOf(
                ProfileFieldRule(
                    ProfileField.HOST,
                    DetailLevel.BASIC,
                    required = true,
                    presets = listOf("eu1", "nam1", "au1").map { "$it.cloud.thethings.network" },
                    check = ProfileFieldSpec::checkHost,
                ),
                ProfileFieldRule(ProfileField.SECRET, DetailLevel.BASIC, required = true, check = ::checkApiKey),
                ProfileFieldRule(ProfileField.APPLICATION_ID, DetailLevel.BASIC, required = true, check = ::checkId),
                ProfileFieldRule(ProfileField.TENANT_ID, DetailLevel.BASIC, default = "ttn", check = ::checkId),
                ProfileFieldRule(ProfileField.DEVICE_IDS, DetailLevel.BASIC, check = ::checkId),
                ProfileFieldRule(ProfileField.TLS, DetailLevel.BASIC, default = "true"),
                ProfileFieldRule(
                    ProfileField.PORT,
                    // The switch for TLS sets it, and The Things Stack knows no other
                    DetailLevel.ALL,
                    default = ProfileFieldSpec.MQTT_TLS_PORT.toString(),
                    check = ProfileFieldSpec::checkPort,
                ),
                ProfileFieldRule(ProfileField.CA_CERTIFICATE, DetailLevel.ALL),
                ProfileFieldRule(ProfileField.TOPIC_OVERRIDE, DetailLevel.ALL),
            ),
        paste = ::pasted,
    )

private fun checkId(text: String) = FieldProblem.ID_FORMAT.takeUnless { id.matches(text) }

/** Says how a key differs from the form The Things Stack gives them today, which it does not promise to keep. */
private fun checkApiKey(text: String): FieldProblem? {
    val parts = text.split('.')
    return when {
        text.any(Char::isWhitespace) -> FieldProblem.KEY_WITH_SPACE
        !text.startsWith(KEY_PREFIX) -> FieldProblem.KEY_PREFIX
        parts.size != KEY_PARTS || parts.first() != KEY_PREFIX -> FieldProblem.KEY_DOTS
        !parts.drop(1).all(keyPart::matches) -> FieldProblem.KEY_CHARACTERS
        parts[1].length != KEY_ID_LENGTH || parts[2].length != KEY_SECRET_LENGTH -> FieldProblem.KEY_LENGTH
        else -> null
    }
}

/** The username that the console shows, `application@tenant`, fills two fields (REQ-F-176). */
private fun pasted(
    field: ProfileField,
    text: String,
): Map<ProfileField, String>? =
    username
        .matchEntire(text)
        ?.takeIf { field == ProfileField.APPLICATION_ID }
        ?.destructured
        ?.let { (application, tenant) ->
            mapOf(ProfileField.APPLICATION_ID to application, ProfileField.TENANT_ID to tenant)
        }
