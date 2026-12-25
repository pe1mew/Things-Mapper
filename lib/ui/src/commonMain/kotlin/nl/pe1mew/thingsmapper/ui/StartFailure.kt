// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.already_running
import nl.pe1mew.thingsmapper.ui.resources.cannot_start
import org.jetbrains.compose.resources.stringResource

/** Why the application cannot start. */
public sealed interface StartFailure {
    public data object AlreadyRunning : StartFailure

    /** Such as a database that cannot be opened; [detail] is what the system says of it. */
    public data class Broken(
        val detail: String,
    ) : StartFailure
}

/** In place of the application, when it cannot start. */
@Composable
public fun StartFailed(
    failure: StartFailure,
    isDark: Boolean,
) {
    ThingsTheme(isDark) {
        Column(
            Modifier.fillMaxSize().background(LocalColours.current.surface).padding(24.dp),
            Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            Alignment.CenterHorizontally,
        ) {
            val title =
                when (failure) {
                    StartFailure.AlreadyRunning -> Res.string.already_running
                    is StartFailure.Broken -> Res.string.cannot_start
                }
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
            if (failure is StartFailure.Broken) Text(failure.detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
