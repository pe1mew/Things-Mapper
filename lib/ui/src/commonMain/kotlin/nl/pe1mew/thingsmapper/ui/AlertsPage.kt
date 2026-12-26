// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import nl.pe1mew.thingsmapper.core.CueSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.cue_group
import nl.pe1mew.thingsmapper.ui.resources.cue_sound
import nl.pe1mew.thingsmapper.ui.resources.cue_sound_help
import nl.pe1mew.thingsmapper.ui.resources.cue_sound_name
import nl.pe1mew.thingsmapper.ui.resources.cue_vibration
import nl.pe1mew.thingsmapper.ui.resources.cue_vibration_help
import nl.pe1mew.thingsmapper.ui.resources.cue_vibration_name
import nl.pe1mew.thingsmapper.ui.resources.off
import org.jetbrains.compose.resources.stringResource

/** What tells of a packet to somebody with the phone in a pocket (FDS-11). */
@Composable
internal fun AlertsPage(parts: SettingsParts) =
    SettingsPageOf(parts) {
        GroupTitle(stringResource(Res.string.cue_group))
        FlagRow(
            parts,
            CueSettings.sound,
            stringResource(Res.string.cue_sound),
            stringResource(Res.string.cue_sound_help),
        )
        if (parts.facts.canVibrate) {
            FlagRow(
                parts,
                CueSettings.vibration,
                stringResource(Res.string.cue_vibration),
                stringResource(Res.string.cue_vibration_help),
            )
        }
    }

/** The row of the overview, with what is on. */
@Composable
internal fun AlertsRow(
    parts: SettingsParts,
    onOpen: () -> Unit,
) {
    val sound = Res.string.cue_sound_name.takeIf { parts.values[CueSettings.sound] }
    val vibration =
        Res.string.cue_vibration_name.takeIf { parts.values[CueSettings.vibration] && parts.facts.canVibrate }
    val words = listOfNotNull(sound, vibration).ifEmpty { listOf(Res.string.off) }.map { phrase(it) }
    PageRow(stringResource(SettingsPage.ALERTS.title), joined(words).text(), Symbol.ALERTS, onClick = onOpen)
}
