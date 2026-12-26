// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.minutes

/** The setting *Theme* (REQ-NF-031). */
public enum class Theme {
    LIGHT,
    DARK,

    /** Follows the system or the car, and on the kiosk the sun (FDS-12.3). */
    AUTO,
}

/** The settings of the group *Display* (FDS-12.2). */
public object DisplaySettings {
    public val theme: SettingKey<Theme> =
        SettingKey.choice(
            "display.theme",
            DetailLevel.BASIC,
            Theme.AUTO,
            Theme.entries,
        )

    /** While a session runs and the app is in front (FDS-2.3). For phones; the desktop follows (WP-2.14). */
    public val keepScreenOn: SettingKey<Boolean> =
        SettingKey.flag("display.keepScreenOn", DetailLevel.BASIC, default = true)

    /** What the kiosk showed last; not a choice of the user. */
    internal val wasNight = SettingKey.flag("display.wasNight", DetailLevel.BASIC, default = false)
}

/** Where the sun is asked for, in degrees. */
public data class Place(
    val lat: Double,
    val lon: Double,
)

/**
 * What the theme *Auto* follows on the kiosk: dark from sunset to sunrise (FDS-12.3). [place] and [time] return null
 * while they are not known, or the clock may be wrong; then it stays as it was, also over a restart.
 */
public class SunTheme(
    private val settings: SettingsStore,
    private val place: suspend () -> Place?,
    private val time: suspend () -> EpochNanos?,
) {
    public val isDark: Flow<Boolean> =
        flow {
            while (true) {
                emit(look())
                delay(1.minutes)
            }
        }.distinctUntilChanged()

    private suspend fun look(): Boolean {
        val before = settings.observe(DisplaySettings.wasNight).value
        val time = time()
        val now = if (time == null) null else place()?.let { isNight(it.lat, it.lon, time) }
        if (now != null && now != before) settings.set(DisplaySettings.wasNight, now)
        return now ?: before
    }
}
