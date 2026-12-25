// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.edit_profile
import nl.pe1mew.thingsmapper.ui.resources.position_source

/** What can be done about a banner here: a phone chooses no receiver, and the file of the owner sets some profiles. */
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

    val chooseSource: List<BannerButton> =
        if (isPhone) {
            emptyList()
        } else {
            listOf(BannerButton(phrase(Res.string.position_source), HomeEvent.OpenSettings(SettingsPage.MAPPING)))
        }
}
