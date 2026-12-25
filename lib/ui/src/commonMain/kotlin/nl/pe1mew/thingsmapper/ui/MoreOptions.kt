// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.ca_set
import nl.pe1mew.thingsmapper.ui.resources.edit_topic
import nl.pe1mew.thingsmapper.ui.resources.field_ca
import nl.pe1mew.thingsmapper.ui.resources.field_topic
import nl.pe1mew.thingsmapper.ui.resources.more_options
import nl.pe1mew.thingsmapper.ui.resources.remove
import org.jetbrains.compose.resources.stringResource

/** Open from the start when something in it is not as usual, so that nothing works unseen (FDS-12.2). */
@Composable
internal fun MoreOptions(parts: EditorParts) {
    val form = parts.form
    val rules = form.spec.fields(DetailLevel.ALL)
    var isOpen by remember(form) { mutableStateOf(rules.any { form.isShown(it, parts.look.showsAll) }) }
    HorizontalDivider(color = LocalColours.current.outline)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isOpen, role = Role.Button) { isOpen = it }
            .heightIn(min = LocalMeasures.current.target),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.more_options), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon((if (isOpen) Symbol.FOLD_IN else Symbol.FOLD_OUT).vector, null)
    }
    if (!isOpen) return
    for (rule in rules) {
        when (rule.field) {
            ProfileField.CA_CERTIFICATE -> OwnAuthority(form)
            ProfileField.TOPIC_OVERRIDE -> TopicField(form, parts.look)
            else -> RuledField(form, rule.field)
        }
    }
}

@Composable
private fun OwnAuthority(form: ProfileForm) {
    if (form.profile.caCertificate == null) return
    Column {
        Text(stringResource(Res.string.field_ca), style = MaterialTheme.typography.bodyLarge)
        val muted = LocalColours.current.onSurfaceVariant
        Text(stringResource(Res.string.ca_set), color = muted, style = MaterialTheme.typography.bodyMedium)
        Link(stringResource(Res.string.remove)) { form.change { it.copy(caCertificate = null) } }
    }
}

/** What the app makes of the other fields, until the user takes it over. */
@Composable
private fun TopicField(
    form: ProfileForm,
    look: FormLook,
) {
    var isEdited by remember(form) { mutableStateOf(form.profile.topicOverride != null) }
    if (isEdited) {
        RuledField(form, ProfileField.TOPIC_OVERRIDE)
        return
    }
    Column {
        val muted = LocalColours.current.onSurfaceVariant
        Text(stringResource(Res.string.field_topic), style = MaterialTheme.typography.bodyLarge)
        for (topic in look.topics) Text(topic, color = muted, style = MaterialTheme.typography.bodyMedium)
        if (look.showsAll) {
            Link(stringResource(Res.string.edit_topic)) {
                form.fill(mapOf(ProfileField.TOPIC_OVERRIDE to look.topics.firstOrNull().orEmpty()))
                isEdited = true
            }
        }
    }
}
