// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.allow_location
import nl.pe1mew.thingsmapper.ui.resources.edit_profile
import nl.pe1mew.thingsmapper.ui.resources.position_source

/** What can be done about a banner here: a phone asks its user, and the file of the owner sets some profiles. */
internal class Remedies(
    val profile: Profile?,
    val isPhone: Boolean,
) {
    val editProfile: List<BannerButton> =
        if (profile == null || profile.id.isOfFile) {
            emptyList()
        } else {
            listOf(BannerButton(phrase(Res.string.edit_profile), HomeEvent.EditProfile))
        }

    /** On a phone only when it is a matter of the right to use the location, which [isRefused] says. */
    fun position(isRefused: Boolean): List<BannerButton> =
        when {
            !isPhone -> {
                listOf(BannerButton(phrase(Res.string.position_source), HomeEvent.OpenSettings(SettingsPage.MAPPING)))
            }

            isRefused -> {
                listOf(BannerButton(phrase(Res.string.allow_location), HomeEvent.AllowLocation))
            }

            else -> {
                emptyList()
            }
        }
}
