// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileService
import nl.pe1mew.thingsmapper.core.with

/** What was filled in for a server that has not accepted it yet, as one text and without the key. */
internal fun ProfileForm.draft(): String {
    val more = listOfNotNull(profile.caCertificate?.let { CERTIFICATE to it })
    val all =
        listOf(TYPE to spec.type.name, TLS to "${profile.tls}") + more + texts.map { it.key.name to it.value.text }
    return all.joinToString("\n") { (name, value) -> "$name=${"$value".onOneLine()}" }
}

/** A new profile with what the [draft] holds; null when there is nothing in it for this build. */
internal fun ProfileService.fromDraft(draft: String): Profile? {
    val values = draft.split('\n').associate { it.substringBefore('=') to it.substringAfter('=', "").asItWas() }
    val form = forms.find { it.type.name == values[TYPE] } ?: return null
    val isPlain = values[TLS] == "false"
    val texts = ProfileField.entries.mapNotNull { field -> values[field.name]?.let { field to it } }.toMap()
    return new(form)
        .copy(tls = !isPlain, insecureAcknowledged = isPlain, caCertificate = values[CERTIFICATE])
        .with(texts)
}

private fun String.onOneLine() = replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")

private fun String.asItWas() = replace("%0A", "\n").replace("%0D", "\r").replace("%25", "%")

private const val TYPE = "type"
private const val TLS = "tls"
private const val CERTIFICATE = "certificate"
