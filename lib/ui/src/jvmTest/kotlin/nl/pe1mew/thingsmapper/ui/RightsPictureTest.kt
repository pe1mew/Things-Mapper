// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlin.test.Test

/** The step that asks for the location, SCR-01 step 4, as the maintainer approved it. */
class RightsPictureTest : ScreenPicture() {
    private val both = RightsState(RightsNeed.LOCATION, LocationRight.OPEN, asksNotifications = true)

    private fun draw(
        name: String,
        state: RightsState,
        size: Pair<Int, Int> = 360 to 740,
        fontScale: Float = 1f,
    ) = compare("rights-$name", size, fontScale) { RightsPage(state) {} }

    @Test
    fun beforeTheFirstSession() = draw("first", both)

    @Test
    fun withLargeLetters() = draw("first-large-font", both, 360 to 1500, fontScale = 2f)

    @Test
    fun onItsSide() = draw("first-landscape", both, 740 to 360)

    @Test
    fun approximate() = draw("approximate", both.copy(location = LocationRight.APPROXIMATE))

    @Test
    fun refused() = draw("refused", both.copy(location = LocationRight.REFUSED))

    @Test
    fun refusedForGood() = draw("blocked", both.copy(location = LocationRight.BLOCKED, asksNotifications = false))

    @Test
    fun switchedOff() = draw("switched-off", RightsState(RightsNeed.LOCATION_SWITCH, LocationRight.PRECISE))

    @Test
    fun onlyTheNotifications() =
        draw("notifications", RightsState(RightsNeed.NOTIFICATIONS, LocationRight.PRECISE, asksNotifications = true))
}
