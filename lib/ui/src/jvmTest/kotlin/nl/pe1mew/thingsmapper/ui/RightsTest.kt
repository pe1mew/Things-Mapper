// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The step before the first session: every answer of the table in FDS-12.1 (TC-SO-07, TC-SE-08). */
@OptIn(ExperimentalTestApi::class)
class RightsTest : MapperOnScreen() {
    /** Its user answers what [answers] says, one after the other. */
    private inner class Phone(
        first: Rights,
    ) : PhoneRights {
        override val rights = MutableStateFlow(first)
        val asked = mutableListOf<String>()
        var answers = ArrayDeque<LocationRight>()
        var allowsNotifications = true

        override suspend fun askLocation() {
            asked += "location"
            rights.update { it.copy(location = answers.removeFirst()) }
        }

        override suspend fun askNotifications(): Boolean {
            asked += "notifications"
            rights.update { it.copy(canAskNotifications = !allowsNotifications) }
            return allowsNotifications
        }

        override fun openAppSettings() {
            asked += "app settings"
        }

        override fun openLocationSettings() {
            asked += "location settings"
        }
    }

    private val nothingYet = Rights(LocationRight.OPEN, isLocationOn = true, canAskNotifications = true)
    private val all = Rights(LocationRight.PRECISE, isLocationOn = true, canAskNotifications = false)
    private val size = DpSize(360.dp, 740.dp)

    private fun onPhone(
        first: Rights,
        vararg answers: LocationRight,
        test: ComposeUiTest.(Phone) -> Unit,
    ) {
        val phone = Phone(first).also { it.answers += answers }
        rights = phone
        platform = "android"
        onScreen(size = size) {
            awaitNamed("Start")
            test(phone)
        }
    }

    @Test
    fun onePressAsksBothAndStarts() {
        prepare()
        onPhone(nothingYet, LocationRight.PRECISE) { phone ->
            press("Start")
            await("Precise location")
            await("Notifications")
            assertEquals(emptyList(), phone.asked)
            click("Allow location")
            awaitNamed("Stop")
            assertEquals(listOf("location", "notifications"), phone.asked)
            assertFalse(has("Allow location"))
        }
    }

    @Test
    fun nothingIsAskedWhenNothingIsMissing() {
        prepare()
        onPhone(all) { phone ->
            press("Start")
            awaitNamed("Stop")
            assertEquals(emptyList(), phone.asked)
        }
    }

    @Test
    fun refusedNotificationsAreNoObstacle() {
        prepare()
        onPhone(nothingYet, LocationRight.PRECISE) { phone ->
            phone.allowsNotifications = false
            press("Start")
            click("Allow location")
            awaitNamed("Stop")
            await("Mapping goes on without notifications")
            press("Close")
            awaitGone("Mapping goes on without notifications")
            // Said once, and never asked again
            press("Stop")
            awaitNamed("Start")
            press("Start")
            awaitNamed("Stop")
            assertEquals(listOf("location", "notifications"), phone.asked)
            assertFalse(has("without notifications"))
        }
    }

    @Test
    fun theApproximateLocationIsNotEnough() {
        prepare()
        onPhone(nothingYet, LocationRight.APPROXIMATE, LocationRight.PRECISE) {
            press("Start")
            click("Allow location")
            await("3 square kilometres")
            assertFalse(isNamed("Stop"))
            click("Switch to precise")
            awaitNamed("Stop")
        }
    }

    @Test
    fun afterTwoRefusalsTheSettingsOfThePhoneHelp() {
        prepare()
        onPhone(nothingYet, LocationRight.REFUSED, LocationRight.BLOCKED) { phone ->
            press("Start")
            click("Allow location")
            await("Location is off for this app")
            click("Allow location")
            await("does not ask again")
            click("Open the phone’s settings")
            waitUntil(timeoutMillis = LONG) { phone.asked.last() == "app settings" }
            // The user comes back; the notifications are still to be asked
            phone.rights.update { it.copy(location = LocationRight.PRECISE) }
            click("Allow notifications")
            awaitNamed("Stop")
        }
    }

    @Test
    fun locationThatIsSwitchedOffHasASettingOfItsOwn() {
        prepare()
        onPhone(all.copy(isLocationOn = false)) { phone ->
            press("Start")
            await("Location is off on this phone")
            click("Location settings")
            waitUntil(timeoutMillis = LONG) { phone.asked == listOf("location settings") }
            phone.rights.update { it.copy(isLocationOn = true) }
            awaitNamed("Stop")
        }
    }

    @Test
    fun goingOnWithoutLeadsBackToTheMap() {
        prepare()
        onPhone(nothingYet, LocationRight.PRECISE) { phone ->
            press("Start")
            click("Go on without")
            awaitGone("Precise location")
            awaitNamed("Start")
            // Much later, in the settings: that is no reason to start by itself
            phone.rights.update { all }
            waitForIdle()
            assertFalse(isNamed("Stop"))
            press("Start")
            awaitNamed("Stop")
        }
    }

    @Test
    fun nodesWithGpsNeedNoLocation() {
        prepare(
            van.copy(deviceIds = listOf("node-1")).withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true)),
        )
        onPhone(nothingYet) { phone ->
            press("Start")
            await("Notifications")
            assertFalse(has("Precise location"))
            click("Allow notifications")
            awaitNamed("Stop")
            assertEquals(listOf("notifications"), phone.asked)
        }
    }

    @Test
    fun aFixedPositionNeedsNoLocation() {
        prepare()
        runBlocking {
            settings.set(ReceiverSettings.source, ReceiverSettings.MANUAL)
            settings.set(ReceiverSettings.latitude, 52.0)
            settings.set(ReceiverSettings.longitude, 5.0)
        }
        onPhone(nothingYet.copy(canAskNotifications = false)) { phone ->
            press("Start")
            awaitNamed("Stop")
            assertEquals(emptyList(), phone.asked)
        }
    }

    @Test
    fun withoutAProfileThatComesFirst() =
        onPhone(nothingYet) {
            press("Start")
            await("Add a profile to start mapping")
            waitForIdle()
            assertFalse(has("Precise location"))
        }

    @Test
    fun theBannerOfAWithdrawnRightLeadsToTheStep() {
        prepare()
        runBlocking { settings.set(AppSettings.askedNotifications, true) }
        onPhone(all, LocationRight.PRECISE) { phone ->
            press("Start")
            awaitReceiver(SourceStatus.Running)
            val source = receivers.sources.getValue(ReceiverPort("/dev/one"))
            drive()
            phone.rights.update { it.copy(location = LocationRight.REFUSED) }
            source.status.value = SourceStatus.Unavailable(SourceProblem.NO_PERMISSION)
            await("location access was withdrawn")
            click("Allow location")
            await("Location is off for this app")
            click("Allow location")
            awaitGone("Location is off for this app")
            // It has not been asked to start
            assertTrue(isNamed("Start"))
        }
    }
}
