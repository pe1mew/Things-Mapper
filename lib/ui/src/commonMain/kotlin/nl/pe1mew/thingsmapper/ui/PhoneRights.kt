// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.coroutines.flow.StateFlow

/** Of the exact location, which a measurement needs (FDS-12.1). */
public enum class LocationRight {
    /** The phone can ask the user. */
    OPEN,

    /** An area of some square kilometres only. */
    APPROXIMATE,

    /** The phone can ask once more. */
    REFUSED,

    /** The phone asks no more: only its settings help. */
    BLOCKED,
    PRECISE,
}

/** What the user lets the app do on this phone. */
public data class Rights(
    val location: LocationRight,
    /** For the whole phone. */
    val isLocationOn: Boolean,
    /** The app may show none yet, and the phone can ask for it. */
    val canAskNotifications: Boolean,
)

/** What a phone asks its user in windows of its own. Each of the questions returns after the answer. */
public interface PhoneRights {
    public val rights: StateFlow<Rights>

    public suspend fun askLocation()

    /** True when the user agrees. */
    public suspend fun askNotifications(): Boolean

    /** The page of this app in the settings of the phone. */
    public fun openAppSettings()

    public fun openLocationSettings()
}
