// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.change_later
import nl.pe1mew.thingsmapper.ui.resources.contribute_no
import nl.pe1mew.thingsmapper.ui.resources.contribute_no_help
import nl.pe1mew.thingsmapper.ui.resources.contribute_question
import nl.pe1mew.thingsmapper.ui.resources.contribute_what
import nl.pe1mew.thingsmapper.ui.resources.contribute_yes
import nl.pe1mew.thingsmapper.ui.resources.contribute_yes_help
import nl.pe1mew.thingsmapper.ui.resources.data_kept_computer
import nl.pe1mew.thingsmapper.ui.resources.data_kept_phone
import nl.pe1mew.thingsmapper.ui.resources.data_kept_text
import nl.pe1mew.thingsmapper.ui.resources.data_title_computer
import nl.pe1mew.thingsmapper.ui.resources.data_title_phone
import nl.pe1mew.thingsmapper.ui.resources.get_started
import nl.pe1mew.thingsmapper.ui.resources.have_profile
import nl.pe1mew.thingsmapper.ui.resources.have_profile_help
import nl.pe1mew.thingsmapper.ui.resources.need_application
import nl.pe1mew.thingsmapper.ui.resources.need_key
import nl.pe1mew.thingsmapper.ui.resources.need_node
import nl.pe1mew.thingsmapper.ui.resources.network_question
import nl.pe1mew.thingsmapper.ui.resources.network_question_help
import nl.pe1mew.thingsmapper.ui.resources.next
import nl.pe1mew.thingsmapper.ui.resources.privacy
import nl.pe1mew.thingsmapper.ui.resources.read_privacy
import nl.pe1mew.thingsmapper.ui.resources.source_question
import nl.pe1mew.thingsmapper.ui.resources.source_step_help
import nl.pe1mew.thingsmapper.ui.resources.welcome_text
import nl.pe1mew.thingsmapper.ui.resources.welcome_title
import nl.pe1mew.thingsmapper.ui.resources.what_you_need
import org.jetbrains.compose.resources.stringResource

/** In place of the application until the first start is done (04 GUI design, SCR-01). */
@Composable
internal fun Onboarding(
    parts: OnboardingParts,
    transfer: ProfileTransfer,
    /** The permissions of a phone; null on a computer. */
    rights: (@Composable () -> Unit)?,
) {
    val step = parts.state.step
    BackCloses(step != null && step != OnboardingStep.WELCOME, parts.back)
    val search = parts.state.connecting?.search
    if (search != null) WhileShown(search, search.attempt) { search.run() }
    OnboardingStepPage(parts, { transfer.on(TransferEvent.Import) }, rights)
    transfer.step?.let { TransferSheets(it, transfer.camera, transfer::on) }
}

@Composable
internal fun OnboardingStepPage(
    parts: OnboardingParts,
    onImport: () -> Unit,
    rights: (@Composable () -> Unit)?,
) {
    val connecting = parts.state.connecting
    when (parts.state.step) {
        // The colour of the page, until it is known
        null, OnboardingStep.DONE -> {
            Blank()
        }

        OnboardingStep.WELCOME -> {
            WelcomePage(parts)
        }

        OnboardingStep.YOUR_DATA -> {
            YourDataPage(parts)
        }

        OnboardingStep.NETWORK -> {
            NetworkPage(parts, onImport)
        }

        OnboardingStep.SERVER -> {
            connecting?.let { ServerStep(it, parts) }
        }

        OnboardingStep.LISTEN -> {
            connecting?.let { ListenPage(it, parts) }
        }

        OnboardingStep.RIGHTS -> {
            if (rights == null) {
                SourceStep(parts)
            } else {
                Box {
                    Blank()
                    rights()
                }
            }
        }
    }
}

@Composable
private fun Blank() = Box(Modifier.fillMaxSize().background(LocalColours.current.surface))

@Composable
private fun WelcomePage(parts: OnboardingParts) =
    StepPage(OnboardingStep.WELCOME, stringResource(Res.string.welcome_title), null, {
        PageButtons { PageButton(stringResource(Res.string.get_started), isMain = true, onClick = parts.next) }
    }) {
        WelcomePicture()
        Text(stringResource(Res.string.welcome_text))
        Text(stringResource(Res.string.what_you_need), style = MaterialTheme.typography.titleMedium)
        Points(phrase(Res.string.need_node), phrase(Res.string.need_application), phrase(Res.string.need_key))
    }

@Composable
private fun YourDataPage(parts: OnboardingParts) {
    val isPhone = LocalIsPhone.current
    val contributes = parts.state.contributes
    var showsPrivacy by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(if (isPhone) Res.string.data_title_phone else Res.string.data_title_computer)
    StepPage(OnboardingStep.YOUR_DATA, title, parts.back, {
        PageButtons { PageButton(stringResource(Res.string.next), isMain = true, onClick = parts.next) }
    }) {
        Card {
            Column(Modifier.padding(16.dp), Arrangement.spacedBy(4.dp)) {
                val kept = if (isPhone) Res.string.data_kept_phone else Res.string.data_kept_computer
                Text(stringResource(kept), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(Res.string.data_kept_text), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (contributes != null) Contributing(contributes) { parts.on(OnboardingEvent.Contribute(it)) }
        Link(stringResource(Res.string.read_privacy)) { showsPrivacy = true }
    }
    if (showsPrivacy) {
        Sheet(
            stringResource(Res.string.privacy),
            { showsPrivacy = false },
        ) { PrivacyText(parts.settings.facts.targets) }
    }
}

/** Two equal answers; *No* is set until the user changes it (REQ-F-081). */
@Composable
private fun Contributing(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Text(stringResource(Res.string.contribute_question), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(Res.string.contribute_what), style = MaterialTheme.typography.bodyMedium)
    Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
        val answers =
            listOf(
                Triple(false, Res.string.contribute_no, Res.string.contribute_no_help),
                Triple(true, Res.string.contribute_yes, Res.string.contribute_yes_help),
            )
        for ((answer, title, help) in answers) {
            Card(isChosen = isOn == answer) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    RadioRow(stringResource(title), isOn == answer, stringResource(help)) { onChange(answer) }
                }
            }
        }
    }
    Note(stringResource(Res.string.change_later))
}

@Composable
private fun NetworkPage(
    parts: OnboardingParts,
    onImport: () -> Unit,
) = StepPage(OnboardingStep.NETWORK, stringResource(Res.string.network_question), parts.back, { Skip(parts) }) {
    Note(stringResource(Res.string.network_question_help))
    val choose = { type: NetworkServerType -> parts.on(OnboardingEvent.Choose(type)) }
    for (type in parts.state.networks) {
        val (name, help) = type.offer ?: continue
        Way(stringResource(name), stringResource(help)) { choose(type) }
    }
    if (parts.state.canImport) {
        Way(stringResource(Res.string.have_profile), stringResource(Res.string.have_profile_help), onImport)
    }
}

/** One tap leads on. */
@Composable
private fun Way(
    title: String,
    help: String,
    onClick: () -> Unit,
) = Card { Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { PageRow(title, help, onClick = onClick) } }

/** On a computer in place of the permissions: with the form of the settings (SCR-09). */
@Composable
private fun SourceStep(parts: OnboardingParts) {
    val settings = parts.settings
    DisposableEffect(Unit) {
        settings.on(SettingsEvent.Open(SettingsPage.MAPPING))
        // Afterwards nobody needs the ports and the receiver of that page
        onDispose { settings.on(SettingsEvent.Open(SettingsPage.OVERVIEW)) }
    }
    StepPage(OnboardingStep.RIGHTS, stringResource(Res.string.source_question), parts.back, {
        PageButtons { PageButton(stringResource(Res.string.next), isMain = true, onClick = parts.next) }
    }) {
        Note(stringResource(Res.string.source_step_help))
        (settings.state.form as? MappingForm)?.let { SourceCard(settings, it) }
        settings.facts.position?.let { StatusCard(it, settings.values) }
    }
}
