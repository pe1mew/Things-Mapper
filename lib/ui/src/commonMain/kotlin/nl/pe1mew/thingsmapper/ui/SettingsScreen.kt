// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.ui.SettingsQuestion.Kind
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.change
import nl.pe1mew.thingsmapper.ui.resources.clear
import nl.pe1mew.thingsmapper.ui.resources.clear_question
import nl.pe1mew.thingsmapper.ui.resources.clear_text
import nl.pe1mew.thingsmapper.ui.resources.discard
import nl.pe1mew.thingsmapper.ui.resources.discard_question
import nl.pe1mew.thingsmapper.ui.resources.failing_question
import nl.pe1mew.thingsmapper.ui.resources.failing_send
import nl.pe1mew.thingsmapper.ui.resources.failing_text
import nl.pe1mew.thingsmapper.ui.resources.format_question
import nl.pe1mew.thingsmapper.ui.resources.http_text
import nl.pe1mew.thingsmapper.ui.resources.keep_editing
import nl.pe1mew.thingsmapper.ui.resources.link_no_profile
import nl.pe1mew.thingsmapper.ui.resources.next_experiment
import nl.pe1mew.thingsmapper.ui.resources.position_no_source
import nl.pe1mew.thingsmapper.ui.resources.public_map
import nl.pe1mew.thingsmapper.ui.resources.save_gives_up_question
import nl.pe1mew.thingsmapper.ui.resources.save_gives_up_text
import nl.pe1mew.thingsmapper.ui.resources.screen_about
import nl.pe1mew.thingsmapper.ui.resources.screen_diagnostics
import nl.pe1mew.thingsmapper.ui.resources.screen_group
import nl.pe1mew.thingsmapper.ui.resources.screen_more
import nl.pe1mew.thingsmapper.ui.resources.screen_on
import nl.pe1mew.thingsmapper.ui.resources.screen_on_help
import nl.pe1mew.thingsmapper.ui.resources.screen_profiles
import nl.pe1mew.thingsmapper.ui.resources.screen_settings
import nl.pe1mew.thingsmapper.ui.resources.show_all_help
import nl.pe1mew.thingsmapper.ui.resources.show_all_settings
import nl.pe1mew.thingsmapper.ui.resources.source_fixed
import nl.pe1mew.thingsmapper.ui.resources.source_receiver
import nl.pe1mew.thingsmapper.ui.resources.switch_off
import nl.pe1mew.thingsmapper.ui.resources.theme
import nl.pe1mew.thingsmapper.ui.resources.theme_auto
import nl.pe1mew.thingsmapper.ui.resources.theme_auto_computer
import nl.pe1mew.thingsmapper.ui.resources.theme_auto_kiosk
import nl.pe1mew.thingsmapper.ui.resources.theme_auto_phone
import nl.pe1mew.thingsmapper.ui.resources.theme_dark
import nl.pe1mew.thingsmapper.ui.resources.theme_drive
import nl.pe1mew.thingsmapper.ui.resources.theme_light
import nl.pe1mew.thingsmapper.ui.resources.tls_question
import nl.pe1mew.thingsmapper.ui.resources.tls_switch_off
import nl.pe1mew.thingsmapper.ui.resources.upload_off
import nl.pe1mew.thingsmapper.ui.resources.wifi_only
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** SCR-09: the overview, or the page that is open in its place. */
@Composable
internal fun SettingsScreen(parts: SettingsParts) {
    BackCloses(parts.state.page != SettingsPage.OVERVIEW) { parts.on(SettingsEvent.Back) }
    val form = parts.state.form
    when (parts.state.page) {
        SettingsPage.OVERVIEW -> Overview(parts)
        SettingsPage.MAPPING -> (form as? MappingForm)?.let { MappingPage(parts, it) }
        SettingsPage.MAP -> MapPage(parts)
        SettingsPage.OWN_MAP -> (form as? OwnMapForm)?.let { OwnMapPage(parts, it) }
        SettingsPage.UPLOAD -> UploadPage(parts)
        SettingsPage.MY_SERVER -> (form as? ServerForm)?.let { ServerPage(parts, it) }
        SettingsPage.ALERTS -> AlertsPage(parts)
        SettingsPage.DISPLAY -> DisplayPage(parts)
    }
    parts.state.question?.let {
        SettingsQuestions(it, { parts.on(SettingsEvent.Cancel) }) { parts.on(SettingsEvent.Confirm) }
    }
}

@Composable
private fun Overview(parts: SettingsParts) {
    val (values, facts) = parts.state.values to parts.facts
    // The frame of the kiosk has the title already
    val title =
        when (parts.place.layout) {
            AppLayout.PHONE -> stringResource(Res.string.screen_more)
            AppLayout.DESKTOP -> stringResource(Res.string.screen_settings)
            AppLayout.KIOSK -> null
        }
    val open = { page: SettingsPage -> { parts.on(SettingsEvent.Open(page)) } }
    Page(title, parts.place.room) {
        Card {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val help = stringResource(Res.string.show_all_help)
                FlagRow(parts, AppSettings.showAll, stringResource(Res.string.show_all_settings), help)
            }
        }
        // Beside the map of the desktop the navigation leads there
        if (parts.place.layout != AppLayout.DESKTOP) {
            val name = facts.profile ?: stringResource(Res.string.link_no_profile)
            PageRow(stringResource(Res.string.screen_profiles), name, Symbol.PROFILES) {
                parts.place.onOpen(Screen.PROFILES)
            }
        }
        val mapping = stringResource(SettingsPage.MAPPING.title)
        PageRow(mapping, values.mappingWords(facts).text(), Symbol.POSITION, onClick = open(SettingsPage.MAPPING))
        val map = stringResource(SettingsPage.MAP.title)
        PageRow(map, stringResource(values[MapSettings.baseMap].title), Symbol.MAP, onClick = open(SettingsPage.MAP))
        if (facts.targets.isNotEmpty()) {
            val upload = stringResource(SettingsPage.UPLOAD.title)
            PageRow(upload, uploadWords(values, facts).text(), Symbol.UPLOAD, onClick = open(SettingsPage.UPLOAD))
        }
        if (facts.canSound) AlertsRow(parts, open(SettingsPage.ALERTS))
        val display = stringResource(SettingsPage.DISPLAY.title)
        PageRow(
            display,
            stringResource(values[DisplaySettings.theme].title),
            Symbol.DISPLAY,
            onClick = open(SettingsPage.DISPLAY),
        )
        if (parts.place.layout != AppLayout.DESKTOP) {
            PageRow(stringResource(Res.string.screen_diagnostics), null, Symbol.DIAGNOSTICS) {
                parts.place.onOpen(Screen.DIAGNOSTICS)
            }
        }
        PageRow(stringResource(Res.string.screen_about), facts.version.ifEmpty { null }, Symbol.ABOUT) {
            parts.place.onOpen(Screen.ABOUT)
        }
    }
}

/** The source of the position, and whether the next session is an experiment. */
private fun SettingValues.mappingWords(facts: SettingsFacts): Phrase {
    val experiment = phrase(Res.string.next_experiment).takeIf { this[MappingSettings.isExperiment] }
    return joined(listOfNotNull(sourceName(this, facts.sources), experiment))
}

/** Of the chosen source; [sources] has those of this build. */
internal fun sourceName(
    values: SettingValues,
    sources: Map<String, PositionLabel>,
): Phrase =
    when (val source = values[ReceiverSettings.source]) {
        "" -> phrase(Res.string.position_no_source)
        ReceiverSettings.MANUAL -> phrase(Res.string.source_fixed)
        else -> sources[source]?.words() ?: phrase(Res.string.source_receiver)
    }

private fun uploadWords(
    values: SettingValues,
    facts: SettingsFacts,
): Phrase {
    val isPublic = TargetId.TTNMAPPER in facts.targets && values[UploadSettings.consent]
    val own = facts.server?.takeIf { TargetId.CUSTOM in facts.targets && values[UploadSettings.customEnabled] }
    val on = listOfNotNull(phrase(Res.string.public_map).takeIf { isPublic }, own?.let { Phrase.Verbatim(it) })
    val wifi = phrase(Res.string.wifi_only).takeIf { values[UploadSettings.wifiOnly] }
    return if (on.isEmpty()) phrase(Res.string.upload_off) else joined(on + listOfNotNull(wifi))
}

@Composable
private fun DisplayPage(parts: SettingsParts) =
    SettingsPageOf(parts) {
        GroupTitle(stringResource(Res.string.theme))
        val key = DisplaySettings.theme
        val change = parts.change(key)
        Column(Modifier.selectableGroup()) {
            for (theme in Theme.entries) {
                val choose = change?.let { { it(theme) } }
                RadioRow(stringResource(theme.title), parts.values[key] == theme, onChoose = choose)
            }
        }
        val auto =
            when {
                parts.isKiosk -> Res.string.theme_auto_kiosk
                LocalIsPhone.current -> Res.string.theme_auto_phone
                else -> Res.string.theme_auto_computer
            }
        Note(parts.help(key) ?: stringResource(auto))
        Note(stringResource(Res.string.theme_drive))
        if (LocalIsPhone.current) {
            GroupTitle(stringResource(Res.string.screen_group))
            val (title, help) = Res.string.screen_on to Res.string.screen_on_help
            FlagRow(parts, DisplaySettings.keepScreenOn, stringResource(title), stringResource(help))
        }
    }

internal val Theme.title: StringResource
    get() =
        when (this) {
            Theme.LIGHT -> Res.string.theme_light
            Theme.DARK -> Res.string.theme_dark
            Theme.AUTO -> Res.string.theme_auto
        }

@Composable
private fun SettingsQuestions(
    question: SettingsQuestion,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val lost = stringResource(Res.string.save_gives_up_text, "${question.count}")
    val words =
        when (question.kind) {
            Kind.SWITCH_OFF -> {
                Triple(Res.string.save_gives_up_question, Res.string.switch_off, lost)
            }

            Kind.CHANGE_FORMAT -> {
                Triple(Res.string.format_question, Res.string.change, lost)
            }

            Kind.SEND_FAILING -> {
                Triple(
                    Res.string.failing_question,
                    Res.string.failing_send,
                    stringResource(Res.string.failing_text),
                )
            }

            Kind.NOT_ENCRYPTED -> {
                Triple(
                    Res.string.tls_question,
                    Res.string.tls_switch_off,
                    stringResource(Res.string.http_text),
                )
            }

            Kind.DISCARD -> {
                Triple(Res.string.discard_question, Res.string.discard, null)
            }

            Kind.CLEAR_TILES -> {
                Triple(
                    Res.string.clear_question,
                    Res.string.clear,
                    stringResource(Res.string.clear_text),
                )
            }
        }
    val (title, action, text) = words
    val cancel = if (question.kind == Kind.DISCARD) Res.string.keep_editing else Res.string.cancel
    Question(stringResource(title), stringResource(action), onCancel, text, stringResource(cancel), onConfirm)
}
