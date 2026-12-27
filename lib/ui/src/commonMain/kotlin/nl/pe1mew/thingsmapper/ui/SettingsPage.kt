// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.CueSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.base_map_own
import nl.pe1mew.thingsmapper.ui.resources.indicator_upload
import nl.pe1mew.thingsmapper.ui.resources.screen_map
import nl.pe1mew.thingsmapper.ui.resources.screen_settings
import nl.pe1mew.thingsmapper.ui.resources.settings_alerts
import nl.pe1mew.thingsmapper.ui.resources.settings_display
import nl.pe1mew.thingsmapper.ui.resources.settings_mapping
import nl.pe1mew.thingsmapper.ui.resources.settings_server
import org.jetbrains.compose.resources.StringResource

/** The pages of the settings (04 GUI design, SCR-09) with what can be set on each. */
internal enum class SettingsPage(
    val title: StringResource,
    val keys: List<SettingKey<*>> = emptyList(),
) {
    OVERVIEW(Res.string.screen_settings),
    MAPPING(
        Res.string.settings_mapping,
        with(MappingSettings) {
            with(ReceiverSettings) { listOf(source, port, baud, latitude, longitude, altitude, approximate) } +
                listOf(isExperiment, experimentName, freshnessWindow, liveThreshold, accuracyWarning, mergeDuplicates)
        },
    ),
    MAP(
        Res.string.screen_map,
        with(MapSettings) { listOf(baseMap, points, lines, gateways, legend, turns, own, cacheSize) },
    ),
    OWN_MAP(Res.string.base_map_own),
    UPLOAD(Res.string.indicator_upload, with(UploadSettings) { listOf(consent, wifiOnly) }),
    MY_SERVER(
        Res.string.settings_server,
        with(UploadSettings) { listOf(customEnabled, customFormat, headers, sendFailingCheck) },
    ),
    ALERTS(Res.string.settings_alerts, with(CueSettings) { listOf(sound, vibration) }),
    DISPLAY(Res.string.settings_display, with(DisplaySettings) { listOf(theme, keepScreenOn) }),
    ;

    /** Where *Back* leads. */
    val parent: SettingsPage
        get() =
            when (this) {
                OWN_MAP -> MAP
                MY_SERVER -> UPLOAD
                else -> OVERVIEW
            }
}

/** What all settings are at one moment. */
@Immutable
internal class SettingValues(
    private val values: Map<SettingKey<*>, Any?> = emptyMap(),
    /** Those of the provisioning file, which the user cannot change (FDS §3.7). */
    private val fixed: Set<SettingKey<*>> = emptySet(),
) {
    @Suppress("UNCHECKED_CAST") // Each key has values of its own type only
    operator fun <T> get(key: SettingKey<T>): T = if (key in values) values[key] as T else key.default

    fun isFixed(key: SettingKey<*>): Boolean = key in fixed

    /** One that is not at its default or that the file sets is shown at both levels (FDS-12.2). */
    fun isShown(key: SettingKey<*>): Boolean =
        key.level.isShown(this[AppSettings.showAll], this[key] == key.default && !isFixed(key))

    fun hidden(page: SettingsPage): Int = page.keys.count { !isShown(it) }
}
