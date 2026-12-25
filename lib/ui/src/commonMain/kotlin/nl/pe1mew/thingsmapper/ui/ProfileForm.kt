// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.text
import nl.pe1mew.thingsmapper.core.usualPort
import nl.pe1mew.thingsmapper.core.with

/**
 * What the user has filled in for one profile (SCR-08). It stays in the memory of the app: a text field that Android
 * restores would write the key to a file.
 */
@Stable
internal class ProfileForm(
    val spec: ProfileFieldSpec,
    private val start: Profile,
    private val secretAtStart: Secret = Secret(""),
) {
    val name = TextFieldState(start.name)
    val secret = TextFieldState(secretAtStart.reveal())
    val texts: Map<ProfileField, TextFieldState> =
        spec.fields.filter { it.field in typed }.associate { it.field to TextFieldState(start.text(it.field)) }

    /** Everything that is not typed. */
    private var choices by mutableStateOf(start)

    private val written by derivedStateOf { choices.with(texts.mapValues { it.value.text.toString() }) }

    val key: Secret get() = Secret(secret.text.toString())

    /** As it would be saved now. */
    val profile: Profile by derivedStateOf {
        val usual = written.applicationId.takeIf { ProfileField.TENANT_ID in texts } ?: written.host
        written.copy(
            name =
                name.text
                    .toString()
                    .trim()
                    .ifEmpty { usual },
            contribute = written.contribute && canContribute,
        )
    }

    /** Without the name of its network a server of one's own cannot contribute (FDS-1.3). */
    val canContribute: Boolean get() = ProfileField.NETWORK_NAME !in texts || written.networkName != null

    val isChanged: Boolean
        get() = written.copy(name = name.text.toString()) != start || key != secretAtStart

    /** Of every field that is not right; also of one that is still empty. */
    val problems: Map<ProfileField, FieldProblem> by derivedStateOf {
        spec.fields
            .mapNotNull { rule -> textOf(rule.field)?.let(rule::problem)?.let { rule.field to it } }
            .toMap()
    }

    val canSave: Boolean
        get() = problems.values.none { it.blocks } && choices.run { tls || insecureAcknowledged }

    fun change(change: (Profile) -> Profile) {
        choices = change(choices)
    }

    /** Off only after the user has accepted that others can read along (REQ-NF-020). */
    fun encrypt(isOn: Boolean) {
        val port = texts[ProfileField.PORT]
        if (port?.text.toString() == usualPort(!isOn).toString()) port?.fill(usualPort(isOn).toString())
        change { it.copy(tls = isOn, insecureAcknowledged = !isOn) }
    }

    fun fill(values: Map<ProfileField, String>) {
        for ((field, text) in values) texts[field]?.fill(text)
    }

    /** Whether the user sees the field (FDS-12.2). */
    fun isShown(
        rule: ProfileFieldRule,
        showsAll: Boolean,
    ): Boolean {
        val isDefault =
            when (rule.field) {
                ProfileField.PORT -> written.port == usualPort(written.tls)
                ProfileField.CA_CERTIFICATE -> written.caCertificate == null
                else -> textOf(rule.field).orEmpty() == rule.default
            }
        return rule.level.isShown(showsAll, isDefault)
    }

    private fun textOf(field: ProfileField): String? =
        if (field == ProfileField.SECRET) {
            secret.text.toString()
        } else {
            texts[field]?.text?.toString()?.trim()
        }

    private companion object {
        val typed =
            ProfileField.entries -
                setOf(ProfileField.SECRET, ProfileField.TLS, ProfileField.CA_CERTIFICATE, ProfileField.DEVICE_IDS)
    }
}

internal fun TextFieldState.fill(text: String) = setTextAndPlaceCursorAtEnd(text)

/** Those that stand under *More options* and those that do not. */
internal fun ProfileFieldSpec.fields(level: DetailLevel): List<ProfileFieldRule> = fields.filter { it.level == level }
