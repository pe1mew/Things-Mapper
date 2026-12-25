// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.UploadChange
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.more_many
import nl.pe1mew.thingsmapper.ui.resources.more_one
import nl.pe1mew.thingsmapper.ui.resources.profile_of_file
import nl.pe1mew.thingsmapper.ui.resources.show_all
import org.jetbrains.compose.resources.stringResource

/** What a page of the settings gets. */
@Immutable
internal class SettingsParts(
    val state: SettingsState,
    val on: (SettingsEvent) -> Unit,
    val place: ScreenPlace,
    /** What this session has sent, null without one. */
    val sent: Phrase? = null,
    /** The latitude and longitude in the middle of the map; null while it has shown no place yet. */
    val centre: () -> Pair<Double, Double>? = { null },
) {
    val values: SettingValues get() = state.values
    val facts: SettingsFacts get() = state.facts
    val isKiosk: Boolean get() = place.layout == AppLayout.KIOSK

    /** Null when the user cannot change it. */
    fun <T> change(key: SettingKey<T>): ((T) -> Unit)? =
        if (values.isFixed(key)) null else ({ value: T -> on(SettingsEvent.Change(key, value)) })

    fun upload(
        key: SettingKey<Boolean>,
        change: (Boolean) -> UploadChange,
    ): ((Boolean) -> Unit)? {
        val send = { isOn: Boolean -> on(SettingsEvent.Upload(change(isOn))) }
        return send.takeUnless { values.isFixed(key) }
    }
}

/** What stands below the name of a setting: who has set it, when the user cannot change it. */
@Composable
internal fun SettingsParts.help(
    key: SettingKey<*>,
    text: String? = null,
): String? = if (values.isFixed(key)) stringResource(Res.string.profile_of_file) else text

/** One page of the settings, below its title, with how many of its settings are not shown. */
@Composable
internal fun SettingsPageOf(
    parts: SettingsParts,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val page = parts.state.page
    Page(stringResource(page.title), parts.place.room, { parts.on(SettingsEvent.Back) }, foot) {
        content()
        Hidden(parts, parts.values.hidden(page))
    }
}

/** Nothing is hidden without a word (FDS-12.2). */
@Composable
internal fun Hidden(
    parts: SettingsParts,
    count: Int,
) {
    if (count == 0) return
    HorizontalDivider(color = LocalColours.current.outline)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val muted = LocalColours.current.onSurfaceVariant
        val isOne = count == 1
        val words = if (isOne) stringResource(Res.string.more_one) else stringResource(Res.string.more_many, "$count")
        Text(words, Modifier.weight(1f), muted, style = MaterialTheme.typography.bodyMedium)
        parts.change(AppSettings.showAll)?.let { change -> Link(stringResource(Res.string.show_all)) { change(true) } }
    }
}
