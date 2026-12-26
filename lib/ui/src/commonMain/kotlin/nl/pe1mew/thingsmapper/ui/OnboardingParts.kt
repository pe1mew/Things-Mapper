// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.skip
import org.jetbrains.compose.resources.stringResource

/** What the pages of the first start get. */
@Immutable
internal class OnboardingParts(
    val state: OnboardingState,
    val on: (OnboardingEvent) -> Unit,
    /** With the source of the position, for a computer. */
    val settings: SettingsParts,
) {
    val back: () -> Unit = { on(OnboardingEvent.Back) }
    val next: () -> Unit = { on(OnboardingEvent.Next) }
}

@Composable
internal fun Points(vararg points: Phrase) {
    for (point in points) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("•", color = LocalColours.current.primary)
            Text(point.text())
        }
    }
}

@Composable
internal fun Skip(parts: OnboardingParts) =
    PageButtons { PageButton(stringResource(Res.string.skip), isMain = false, onClick = parts.next) }
