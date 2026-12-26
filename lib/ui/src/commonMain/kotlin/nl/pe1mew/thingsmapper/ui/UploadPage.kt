// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadChange
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.consent_help
import nl.pe1mew.thingsmapper.ui.resources.contribute
import nl.pe1mew.thingsmapper.ui.resources.copied
import nl.pe1mew.thingsmapper.ui.resources.copy
import nl.pe1mew.thingsmapper.ui.resources.installation_id
import nl.pe1mew.thingsmapper.ui.resources.installation_id_help
import nl.pe1mew.thingsmapper.ui.resources.off
import nl.pe1mew.thingsmapper.ui.resources.on
import nl.pe1mew.thingsmapper.ui.resources.server_none
import nl.pe1mew.thingsmapper.ui.resources.settings_server
import nl.pe1mew.thingsmapper.ui.resources.this_session
import nl.pe1mew.thingsmapper.ui.resources.upload_profiles
import nl.pe1mew.thingsmapper.ui.resources.wifi_only
import nl.pe1mew.thingsmapper.ui.resources.wifi_only_help
import org.jetbrains.compose.resources.stringResource

/** Where the measurements go (FDS-10.1). */
@Composable
internal fun UploadPage(parts: SettingsParts) =
    SettingsPageOf(parts) {
        val (values, facts) = parts.values to parts.facts
        if (TargetId.TTNMAPPER in facts.targets) {
            Card {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val key = UploadSettings.consent
                    val change = parts.upload(key) { UploadChange.Consent(it) }
                    val help = parts.help(key, stringResource(Res.string.consent_help))
                    SwitchRow(stringResource(Res.string.contribute), help, values[key], onChange = change)
                }
            }
        }
        parts.sent?.let {
            GroupTitle(stringResource(Res.string.this_session))
            Text(it.text(), style = MaterialTheme.typography.bodyLarge)
        }
        if (TargetId.CUSTOM in facts.targets) {
            val state =
                when {
                    facts.server == null -> {
                        phrase(Res.string.server_none)
                    }

                    values[UploadSettings.customEnabled] -> {
                        joined(
                            listOf(phrase(Res.string.on), Phrase.Verbatim(facts.server)),
                        )
                    }

                    else -> {
                        joined(listOf(phrase(Res.string.off), Phrase.Verbatim(facts.server)))
                    }
                }
            PageRow(stringResource(Res.string.settings_server), state.text()) {
                parts.on(SettingsEvent.Open(SettingsPage.MY_SERVER))
            }
        }
        val wifi = UploadSettings.wifiOnly
        val change = parts.upload(wifi) { UploadChange.WifiOnly(it) }
        val help = parts.help(wifi, stringResource(Res.string.wifi_only_help))
        SwitchRow(stringResource(Res.string.wifi_only), help, values[wifi], onChange = change)
        Note(stringResource(Res.string.upload_profiles))
        Installation(facts.installation, canCopy = !parts.isKiosk)
    }

/** Read only; nothing in the app resets it (FDS §3.8). */
@Composable
internal fun Installation(
    id: String,
    /** The kiosk has no other program to paste it in. */
    canCopy: Boolean,
) {
    GroupTitle(stringResource(Res.string.installation_id))
    val style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LocalIdFont.current)
    Text(id, style = style)
    Note(stringResource(Res.string.installation_id_help))
    if (!canCopy) return
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var isCopied by remember { mutableStateOf(false) }
    Link(stringResource(if (isCopied) Res.string.copied else Res.string.copy)) {
        scope.launch {
            clipboard.setClipEntry(plainText(id))
            isCopied = true
        }
    }
}

/** For the clipboard of the platform. */
internal expect fun plainText(text: String): ClipEntry

/** The text in it, if there is any. */
internal expect suspend fun ClipEntry.words(): String?
