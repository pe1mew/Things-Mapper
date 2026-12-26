// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.text
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.ca_unreadable
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.contribute
import nl.pe1mew.thingsmapper.ui.resources.encrypted
import nl.pe1mew.thingsmapper.ui.resources.field_ca
import nl.pe1mew.thingsmapper.ui.resources.field_host
import nl.pe1mew.thingsmapper.ui.resources.field_name
import nl.pe1mew.thingsmapper.ui.resources.field_nodes
import nl.pe1mew.thingsmapper.ui.resources.field_tls
import nl.pe1mew.thingsmapper.ui.resources.field_type
import nl.pe1mew.thingsmapper.ui.resources.import_question
import nl.pe1mew.thingsmapper.ui.resources.import_with_key
import nl.pe1mew.thingsmapper.ui.resources.import_without_key
import nl.pe1mew.thingsmapper.ui.resources.import_without_password
import nl.pe1mew.thingsmapper.ui.resources.key_included
import nl.pe1mew.thingsmapper.ui.resources.no
import nl.pe1mew.thingsmapper.ui.resources.not_encrypted
import nl.pe1mew.thingsmapper.ui.resources.parts
import nl.pe1mew.thingsmapper.ui.resources.save
import nl.pe1mew.thingsmapper.ui.resources.send_to_custom
import nl.pe1mew.thingsmapper.ui.resources.source
import nl.pe1mew.thingsmapper.ui.resources.yes
import org.jetbrains.compose.resources.stringResource

/** What a file holds, before it is saved. */
@Composable
internal fun ImportSheet(
    step: TransferStep.Import,
    on: (TransferEvent) -> Unit,
) {
    val foot: @Composable ColumnScope.() -> Unit = {
        val note =
            when {
                step.found.secret != null -> Res.string.import_with_key
                step.needsKey -> Res.string.import_without_key
                else -> Res.string.import_without_password
            }
        val muted = LocalColours.current.onSurfaceVariant
        Text(stringResource(note), color = muted, style = MaterialTheme.typography.bodyMedium)
        PageButtons {
            PageButton(stringResource(Res.string.cancel), isMain = false) { on(TransferEvent.Close) }
            PageButton(stringResource(Res.string.save), isMain = true) { on(TransferEvent.Save) }
        }
    }
    Sheet(stringResource(Res.string.import_question), { on(TransferEvent.Close) }, foot) {
        Card {
            Column(Modifier.padding(12.dp), Arrangement.spacedBy(8.dp)) {
                for ((name, value, isWarning) in facts(step)) Fact(name, value, isWarning)
            }
        }
    }
    if (step.asksPlain) PlainQuestion({ on(TransferEvent.Answer(false)) }) { on(TransferEvent.Answer(true)) }
}

private data class ProfileFact(
    val name: String,
    val value: String,
    val isWarning: Boolean = false,
)

/** Everything the profile would do, so that nothing of it comes unseen from somebody else. */
@Composable
private fun facts(step: TransferStep.Import): List<ProfileFact> {
    val profile = step.found.profile
    val typed =
        listOf(
            ProfileField.APPLICATION_ID,
            ProfileField.TENANT_ID,
            ProfileField.USERNAME,
            ProfileField.NETWORK_NAME,
            ProfileField.TOPIC_PREFIX,
            ProfileField.TOPIC_OVERRIDE,
        ).filter { profile.text(it).isNotEmpty() }
            .map { ProfileFact(stringResource(it.label(profile.type)), profile.text(it)) }
    val encryption = stringResource(if (profile.tls) Res.string.encrypted else Res.string.not_encrypted)
    val server =
        listOf(
            ProfileFact(stringResource(Res.string.field_name), profile.name),
            ProfileFact(stringResource(Res.string.field_type), stringResource(profile.type.title)),
            ProfileFact(stringResource(Res.string.field_host), "${profile.host}:${profile.port}"),
            ProfileFact(stringResource(Res.string.field_tls), encryption, !profile.tls),
        )
    val authority =
        ProfileFact(
            stringResource(Res.string.field_ca),
            step.authority.joinToString("\n").ifEmpty { stringResource(Res.string.ca_unreadable) },
            step.authority.isEmpty(),
        ).takeIf { profile.caCertificate != null }
    val uploads =
        listOfNotNull(
            ProfileFact(stringResource(Res.string.contribute), yesOrNo(profile.contribute)),
            ProfileFact(stringResource(Res.string.send_to_custom), yesOrNo(profile.sendToCustom))
                .takeIf { step.hasCustom },
            ProfileFact(stringResource(Res.string.key_included), yesOrNo(step.found.secret != null)),
            ProfileFact(stringResource(Res.string.source), step.source.text()),
        )
    val nodes = ProfileFact(stringResource(Res.string.field_nodes), nodesOf(profile))
    return server + typed + listOfNotNull(authority) + nodes + uploads
}

@Composable
private fun nodesOf(profile: Profile): String {
    val all = profile.nodes.text().takeIf { profile.allNodes || profile.deviceIds.isEmpty() }
    val each =
        profile.deviceIds.map { node ->
            val mode = profile.modeOf(node)
            if (mode == null) node else stringResource(Res.string.parts, node, modeWords(mode, null).text())
        }
    return (listOfNotNull(all) + each).joinToString("\n")
}

@Composable
private fun yesOrNo(isYes: Boolean) = stringResource(if (isYes) Res.string.yes else Res.string.no)

@Composable
private fun Fact(
    name: String,
    value: String,
    isWarning: Boolean,
) = Column(Modifier.fillMaxWidth()) {
    val colours = LocalColours.current
    Text(name, color = colours.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    val colour = if (isWarning) colours.warnText else colours.onSurface
    Text(value, color = colour, style = MaterialTheme.typography.bodyMedium)
}
