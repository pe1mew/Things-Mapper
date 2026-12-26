// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.allow_location
import nl.pe1mew.thingsmapper.ui.resources.allow_notifications
import nl.pe1mew.thingsmapper.ui.resources.go_without
import nl.pe1mew.thingsmapper.ui.resources.location_settings
import nl.pe1mew.thingsmapper.ui.resources.phone_settings
import nl.pe1mew.thingsmapper.ui.resources.rights_approximate
import nl.pe1mew.thingsmapper.ui.resources.rights_approximate_text
import nl.pe1mew.thingsmapper.ui.resources.rights_blocked_text
import nl.pe1mew.thingsmapper.ui.resources.rights_intro
import nl.pe1mew.thingsmapper.ui.resources.rights_location
import nl.pe1mew.thingsmapper.ui.resources.rights_location_text
import nl.pe1mew.thingsmapper.ui.resources.rights_notifications
import nl.pe1mew.thingsmapper.ui.resources.rights_notifications_text
import nl.pe1mew.thingsmapper.ui.resources.rights_refused
import nl.pe1mew.thingsmapper.ui.resources.rights_refused_text
import nl.pe1mew.thingsmapper.ui.resources.rights_switched_off
import nl.pe1mew.thingsmapper.ui.resources.rights_title
import nl.pe1mew.thingsmapper.ui.resources.rights_when
import nl.pe1mew.thingsmapper.ui.resources.rights_without
import nl.pe1mew.thingsmapper.ui.resources.switch_to_precise
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Over the application, whose screen is there again afterwards (04 GUI design, SCR-01 step 4). */
@Composable
internal fun RightsPage(
    state: RightsState,
    /** As a step of the first start, from which it leads back. */
    onBack: (() -> Unit)? = null,
    on: (RightsEvent) -> Unit,
) {
    val need = state.need ?: return
    val withoutIt = { on(RightsEvent.GoWithout) }
    BackCloses(true, onBack ?: withoutIt)
    // A tap beside the buttons does not reach the map below
    val cover = Modifier.fillMaxSize().background(LocalColours.current.surface).pointerInput(Unit) {}
    val isAnswered = need == RightsNeed.LOCATION_SWITCH || state.location != LocationRight.OPEN
    val isLocation = need != RightsNeed.NOTIFICATIONS
    val title = stringResource(Res.string.rights_title)
    val foot: @Composable ColumnScope.() -> Unit = {
        if (isLocation) Note(stringResource(if (isAnswered) Res.string.rights_without else Res.string.rights_when))
        PageButtons {
            PageButton(stringResource(Res.string.go_without), isMain = false, onClick = withoutIt)
            PageButton(stringResource(state.button(need)), isMain = true) { on(RightsEvent.Allow) }
        }
    }
    val questions: @Composable ColumnScope.() -> Unit = {
        if (!isLocation || !isAnswered) Text(stringResource(Res.string.rights_intro))
        if (isLocation) {
            val (name, text) = state.location(need)
            Question(name, text)
        }
        if (state.asksNotifications) Question(Res.string.rights_notifications, Res.string.rights_notifications_text)
    }
    if (onBack == null) {
        Box(cover) { Page(title, WindowInsets.safeDrawing.asPaddingValues(), foot = foot, content = questions) }
    } else {
        StepPage(OnboardingStep.RIGHTS, title, onBack, foot, questions)
    }
}

@Composable
private fun Question(
    title: StringResource,
    text: StringResource,
) = Card {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Note(stringResource(text))
    }
}

private fun RightsState.location(need: RightsNeed): Pair<StringResource, StringResource> =
    when {
        need == RightsNeed.LOCATION_SWITCH -> Res.string.rights_switched_off to Res.string.rights_refused_text
        location == LocationRight.APPROXIMATE -> Res.string.rights_approximate to Res.string.rights_approximate_text
        location == LocationRight.REFUSED -> Res.string.rights_refused to Res.string.rights_refused_text
        location == LocationRight.BLOCKED -> Res.string.rights_refused to Res.string.rights_blocked_text
        else -> Res.string.rights_location to Res.string.rights_location_text
    }

private fun RightsState.button(need: RightsNeed): StringResource =
    when (need) {
        RightsNeed.NOTIFICATIONS -> {
            Res.string.allow_notifications
        }

        RightsNeed.LOCATION_SWITCH -> {
            Res.string.location_settings
        }

        RightsNeed.LOCATION -> {
            when (location) {
                LocationRight.APPROXIMATE -> Res.string.switch_to_precise
                LocationRight.BLOCKED -> Res.string.phone_settings
                else -> Res.string.allow_location
            }
        }
    }
