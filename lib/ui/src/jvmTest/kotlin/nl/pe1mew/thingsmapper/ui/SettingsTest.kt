// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.OwnMap
import nl.pe1mew.thingsmapper.map.OwnMapStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** SCR-09 on the whole application: TC-SO-05, TC-SO-12, TC-PO-18, TC-UP-08, 09, 26 and TC-MA-04. */
@OptIn(ExperimentalTestApi::class)
class SettingsTest : MapperOnScreen() {
    private val desk = DpSize(1000.dp, 900.dp)

    private fun <T> set(
        key: SettingKey<T>,
        value: T,
    ) = runBlocking { settings.set(key, value) }

    private fun <T> now(key: SettingKey<T>): T = settings.observe(key).value

    private fun <T> ComposeUiTest.awaitSet(
        key: SettingKey<T>,
        value: T,
    ) = waitUntil("${key.name} is ${now(key)}", LONG) { now(key) == value }

    /** Scrolls to it where that can be done. */
    private fun SemanticsNodeInteraction.inSight() =
        apply {
            val around = generateSequence(fetchSemanticsNode()) { it.parent }
            if (around.any { SemanticsActions.ScrollBy in it.config }) performScrollTo()
        }

    private fun ComposeUiTest.awaitNode(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        waitUntil(matcher.description, LONG) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return onNode(matcher).inSight()
    }

    private fun ComposeUiTest.click(text: String) = awaitNode(hasText(text)).performClick()

    private fun ComposeUiTest.answer(text: String) = onAllNodesWithText(text).onLast().performClick()

    private fun ComposeUiTest.switch(text: String): SemanticsNodeInteraction =
        awaitNode(isToggleable() and hasText(text, substring = true))

    private fun ComposeUiTest.radio(text: String): SemanticsNodeInteraction =
        awaitNode(isSelectable() and hasText(text))

    private fun ComposeUiTest.field(label: String): SemanticsNodeInteraction =
        awaitNode(hasSetTextAction() and hasText(label, substring = true))

    private fun ComposeUiTest.awaitGone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    private fun onPage(
        vararg pages: String,
        test: ComposeUiTest.() -> Unit,
    ) = onScreen(size = desk) {
        click("Settings")
        await("Show all settings")
        for (page in pages) {
            // The name of the map stands in the navigation too
            awaitNode(hasText(page) and hasText(states.getValue(page), substring = true)).performClick()
        }
        if (pages.isNotEmpty()) awaitNamed("Back")
        test()
    }

    /** What the rows say below their names, at first. */
    private val states =
        mapOf("Mapping" to "", "Map" to "Standard", "Upload" to "", "My server" to "", "Display" to "Auto")

    @Test
    fun theOverviewSaysWhatIsSet() {
        prepare()
        set(UploadSettings.consent, true)
        set(UploadSettings.wifiOnly, true)
        set(MappingSettings.isExperiment, true)
        onPage {
            await("GNSS receiver · next an experiment")
            await("ttnmapper.org · Wi-Fi only")
            assertTrue(has("Standard") && has("Auto"))
        }
    }

    /** TC-SO-12. */
    @Test
    fun theSwitchShowsEverythingAndChangesNothing() =
        onPage("Mapping") {
            await("4 more settings")
            assertFalse(has("Oldest position to use"))
            click("Show all")
            await("Oldest position to use")
            assertTrue(has("Late after") && has("Warn about accuracy") && has("Merge duplicate packets"))
            assertFalse(has("more settings"))
            assertEquals(10, now(MappingSettings.freshnessWindow))
            // What is not at its default stays in sight
            click("Warn about accuracy")
            onNodeWithText("over 20 m").performClick()
            awaitSet(MappingSettings.accuracyWarning, 20)
            set(AppSettings.showAll, false)
            await("3 more settings")
            assertTrue(has("Warn about accuracy") && !has("Late after"))
        }

    /** What the owner of the computer has set is in sight too, and stays as it is. */
    @Test
    fun whatTheFileSetsCannotBeChanged() {
        fixed[MappingSettings.freshnessWindow] = 7
        fixed[ReceiverSettings.source] = ReceiverSettings.MANUAL
        fixed[ReceiverSettings.latitude] = 52.0
        fixed[ReceiverSettings.longitude] = 5.0
        fixed[DisplaySettings.theme] = Theme.DARK
        onPage("Mapping") {
            await("3 more settings")
            onNode(hasText("Oldest position to use") and hasText("7 s")).assertIsNotEnabled()
            radio("Fixed position").assertIsNotEnabled().assertIsSelected()
            assertFalse(has("Latitude"))
            assertTrue(has("set by the settings file"))
            await("52.00000, 5.00000")
            press("Back")
            click("Display")
            radio("Light").assertIsNotEnabled()
        }
    }

    /** TC-PO-18: the first receiver that is plugged in is taken without a question. */
    @Test
    fun aReceiverIsChosenAndTellsWhatIsWrong() =
        onPage("Mapping") {
            await("not chosen yet")
            radio("GNSS receiver").performClick()
            await("No receiver found")
            receivers.found = listOf("/dev/serial/by-id/usb-u-blox_AG_7_GPS-if00")
            await("Port")
            click("Port")
            onAllNodesWithText("USB: u-blox AG 7 GPS").onLast().performClick()
            awaitSet(ReceiverSettings.port, receivers.found.single())
            val port = ReceiverPort(receivers.found.single())
            waitUntil(timeoutMillis = LONG) { receivers.sources[port]?.status?.value == SourceStatus.Running }
            await("connected, no position yet")
            val receiver = receivers.sources.getValue(port)
            for ((problem, words) in mapOf(
                SourceProblem.NOT_CONNECTED to "receiver not connected",
                SourceProblem.NO_PERMISSION to "no right to read this port",
                SourceProblem.IN_USE to "port in use by another program",
                SourceProblem.UNREADABLE to "no data on this port at 9600 baud",
            )) {
                receiver.status.value = SourceStatus.Unavailable(problem)
                await(words)
            }
            receiver.status.value = SourceStatus.Running
            val fix = Fix(clock.now(), 52.0, 5.0, PositionLabel.NMEA, accuracyM = 4.0, satellites = 11)
            receiver.fixes.tryEmit(fix)
            await("4 m · 11 sat ·")
            assertTrue(has("52.00000, 5.00000"))
            click("Speed")
            onNodeWithText("38400 baud").performClick()
            awaitSet(ReceiverSettings.baud, 38_400)
            waitUntil(timeoutMillis = LONG) { receivers.sources.keys.any { it?.baud == 38_400 } }
        }

    @Test
    fun theOnlyPortIsTaken() {
        receivers.found = listOf("/dev/serial0")
        onPage("Mapping") {
            await("GNSS receiver")
            radio("GNSS receiver").performClick()
            awaitSet(ReceiverSettings.source, "position-fake")
            assertEquals("/dev/serial0", now(ReceiverSettings.port))
            await("Shield (GPIO)")
        }
    }

    /** TC-PO-18: the source stays what it was until the user has said where the fixed position is. */
    @Test
    fun aFixedPosition() {
        prepare()
        set(MapSettings.view, "51.5,4.25,14.0")
        onPage("Mapping") {
            radio("Fixed position").performClick()
            await("Use this position")
            onNodeWithText("Use this position").assertIsNotEnabled()
            assertEquals("position-fake", now(ReceiverSettings.source))
            click("Use the centre of the map")
            field("Latitude").assertTextContains("51.50000")
            field("Longitude").assertTextContains("4.25000")
            field("Latitude").performTextReplacement("95")
            field("Longitude").performTextReplacement("5,25")
            await("This is no place on earth")
            field("Latitude").performTextReplacement("52,5")
            awaitGone("This is no place on earth")
            field("Height above").performTextInput("x")
            await("This is no place on earth")
            field("Height above").performTextReplacement("4.2")
            click("Use this position")
            awaitSet(ReceiverSettings.source, ReceiverSettings.MANUAL)
            assertEquals(52.5 to 5.25, now(ReceiverSettings.latitude) to now(ReceiverSettings.longitude))
            assertEquals(4.2, now(ReceiverSettings.altitude))
            await("fixed position")
            await("52.50000, 5.25000")
            field("Latitude").performTextReplacement("1")
            // Typed and not taken over
            press("Back")
            await("Discard your changes?")
            click("Discard")
            await("Show all settings")
            assertEquals(52.5, now(ReceiverSettings.latitude))
        }
    }

    /** FDS-4.4: the limit counts for the indicator and for the page alike. */
    @Test
    fun theLimitOfTheAccuracyIsTheUsers() {
        prepare()
        for ((limit, tone) in listOf(10 to Tone.OK, 5 to Tone.WARN)) {
            set(MappingSettings.accuracyWarning, limit)
            onScreen(size = desk) {
                awaitReceiver(SourceStatus.Running)
                val receiver = receivers.sources.getValue(ReceiverPort("/dev/one"))
                waitUntil(timeoutMillis = LONG) { receiver.fixes.subscriptionCount.value > 0 }
                val fix = Fix(clock.now(), 52.0, 5.0, PositionLabel.NMEA, accuracyM = 6.0, satellites = 11)
                receiver.fixes.tryEmit(fix)
                awaitNamed("6 m · 11 sat")
                val home = HomeModel(app, StartReport(Recovery(emptyList(), 0)), isKiosk = false)
                runBlocking {
                    withTimeout(LONG) {
                        home.state.first { home ->
                            home.indicators.any { it.kind == IndicatorKind.POSITION && it.tone == tone }
                        }
                    }
                }
                val status = PositionStatus(PositionState.Current(fix), fix.time)
                assertEquals(tone, status.words(SettingValues(mapOf(MappingSettings.accuracyWarning to limit))).second)
            }
        }
    }

    /** The card on the map leads to the form. */
    @Test
    fun theMapAsksForTheSource() {
        prepare()
        set(ReceiverSettings.source, "")
        onScreen(size = desk) {
            click("Start mapping")
            await("Choose where the position comes from")
            click("Choose the source")
            await("Where does the position come from?")
        }
    }

    @Test
    fun anExperimentHasAName() =
        onPage("Mapping") {
            assertFalse(has("Empty: experiment_id-1"))
            switch("The next session is an experiment").assertIsOff().performClick()
            await("Empty: experiment_id-1")
            field("Name").performTextInput("North side ")
            awaitSet(MappingSettings.experimentName, "North side")
            assertTrue(now(MappingSettings.isExperiment))
        }

    @Test
    fun theLayersAreTheSameAsOnTheMap() =
        onPage("Map") {
            await("2 more settings")
            switch("Lines").assertIsOn().performClick()
            awaitSet(MapSettings.lines, false)
            radio("Grey").performClick()
            awaitSet(MapSettings.baseMap, BaseMap.GREY)
            // Turning is for a phone and a car (REQ-F-200)
            assertFalse(has("Follow rotation"))
        }

    /** REQ-F-061, REQ-F-069, TC-MA-04. */
    @Test
    fun theUserEntersAMapOfTheirOwn() =
        onScreen(size = desk) {
            press("Map layers")
            await("Own map")
            click("Own map")
            await("Address of the tiles")
            onNodeWithText("Save").assertIsNotEnabled()
            field("Address of the tiles").performTextInput("http://{s}.maps.example/{z}/{x}.png")
            field("Name of the source").performTextInput("© Example maps")
            await("not all in the address")
            field("Address of the tiles").performTextReplacement("http://{s}.maps.example/{z}/{x}/{y}.png")
            field("Subdomains").performTextReplacement("one, two")
            field("Highest zoom").performTextReplacement("25")
            await("From 0 to 19")
            field("Highest zoom").performTextReplacement("17")
            onNodeWithText("Save").assertIsNotEnabled()
            switch("I may use this map").performClick()
            asked.clear()
            onNodeWithText("Save").assertIsEnabled().performClick()
            await("Connect without encryption?")
            assertEquals("", now(MapSettings.own))
            answer("Do not encrypt")
            awaitSet(MapSettings.baseMap, BaseMap.OWN)
            val own = OwnMap(Secret(""), "© Example maps", 0..17, listOf("one", "two"), acceptsHttp = true)
            assertEquals(own, stored()?.copy(address = Secret("")))
            await("entered")
            onNode(isSelectable() and hasText("Map")).performClick()
            waitUntil(timeoutMillis = LONG) { asked.any { "one.maps.example" in it || "two.maps.example" in it } }
            await("© Example maps")
            assertFalse(asked.any { "openstreetmap" in it })
        }

    private fun stored() = runBlocking { OwnMapStore(settings, secrets).current.first() }

    /** Without its address, such as after the keyring was lost, the usual map stands in. */
    @Test
    fun aMapThatCannotBeReadLeavesTheUsualOne() {
        set(MapSettings.baseMap, BaseMap.OWN)
        set(MapSettings.own, "1\n0-19\nfalse\n\nmaps")
        onScreen(size = desk) {
            awaitNamed("© OpenStreetMap contributors")
            waitUntil(timeoutMillis = LONG) { asked.any { "openstreetmap" in it } }
            press("Map layers")
            radio("Standard").assertIsSelected()
        }
    }

    @Test
    fun theTilesAreClearedAfterAQuestion() {
        val tile = supplyFolder.resolve("one").apply { writeBytes(ByteArray(2_500_000)) }
        onPage("Map") {
            await("2 MB")
            click("Clear")
            await("Clear the stored map tiles?")
            answer("Cancel")
            awaitGone("Clear the stored map tiles?")
            assertTrue(tile.exists())
            click("Clear")
            answer("Clear")
            await("none")
            assertFalse(tile.exists())
        }
    }

    @Test
    fun lessRoomForTilesCountsAtOnce() {
        set(AppSettings.showAll, true)
        onPage("Map") {
            await("Room for them")
            assertTrue(has("1 MB"))
            click("Room for them")
            onNodeWithText("500 MB").performClick()
            awaitSet(MapSettings.cacheSize, 500)
            waitUntil(timeoutMillis = LONG) { supply.store.maxBytes == 500_000_000L }
        }
        set(MapSettings.cacheSize, 0)
    }

    /** TC-UP-09: the id is there to read and to copy, and nothing resets it. */
    @Test
    fun theUploads() {
        prepare()
        onPage("Upload") {
            await("id-1")
            assertTrue(has("Marks the uploads of this installation"))
            assertFalse(has("Reset"))
            switch("Contribute to ttnmapper.org").assertIsOff().performClick()
            awaitSet(UploadSettings.consent, true)
            switch("Wi-Fi only").performClick()
            awaitSet(UploadSettings.wifiOnly, true)
            // Nothing waits, so nothing is asked
            switch("Contribute to ttnmapper.org").assertIsOn().performClick()
            awaitSet(UploadSettings.consent, false)
            assertTrue(has("no address yet"))
        }
    }

    /** FDS-10.1, TC-UP-26. */
    @Test
    fun theAppAsksBeforeMeasurementsAreGivenUp() {
        prepare(van.copy(contribute = true))
        set(UploadSettings.consent, true)
        http.onRequest = { HttpAnswer.NoAnswer("no network") }
        onScreen(size = desk) {
            runBlocking { app.open() }
            click("Start mapping")
            await("Stop mapping")
            drive()
            await("52.00000, 5.00000")
            receive()
            // The next one makes the place of the packet certain
            drive(lat = 52.0001)
            awaitNamed("retry in")
            click("Settings")
            click("Upload")
            await("1 waiting")
            switch("Contribute to ttnmapper.org").performClick()
            await("Measurements that will not be sent any more: 1")
            answer("Cancel")
            awaitGone("will not be sent")
            assertTrue(now(UploadSettings.consent))
            switch("Contribute to ttnmapper.org").performClick()
            await("will not be sent")
            answer("Switch off")
            awaitSet(UploadSettings.consent, false)
            val session =
                runBlocking {
                    stores.sessions
                        .sessions()
                        .first()
                        .single()
                }
            val summary = runBlocking { stores.sessions.summary(session.id).first() }
            val uploads = checkNotNull(summary).uploads[TargetId.TTNMAPPER].orEmpty()
            assertEquals(mapOf(OutboxState.DISCARDED to 1), uploads.mapValues { it.value.toInt() })
        }
    }

    /** TC-UP-08 on the screen: everything that is typed is stored together. */
    @Test
    fun aServerOfOnesOwn() {
        set(AppSettings.showAll, true)
        onPage("Upload", "My server") {
            switch("Send to my server").assertIsNotEnabled()
            assertTrue(has("First fill in and save the address"))
            onNodeWithText("Save").assertIsNotEnabled()
            field("Address (URL)").performTextInput("mapper.example/hook")
            onNodeWithText("Save").assertIsNotEnabled()
            field("Address (URL)").performTextReplacement("https://mapper.example/hook/t0ken")
            click("Authorisation")
            onNodeWithText("User name and password").performClick()
            field("User name and password").performTextInput("me")
            onNodeWithText("Save").assertIsNotEnabled()
            field("User name and password").performTextReplacement("me:s3cret")
            radio("The Things Stack uplink with position").performClick()
            click("Add header")
            field("Name").performTextInput("Host")
            await("A name is wrong")
            field("Name").performTextReplacement("X-Run")
            field("Value").performTextInput("{experiment}")
            onNodeWithText("Save").assertIsEnabled().performClick()
            await("Profiles have a switch of their own for it")
            val stored = runBlocking { app.endpoint.input() }
            val header = HttpHeader("X-Run", Secret("{experiment}"))
            val address = Secret("https://mapper.example/hook/t0ken")
            assertEquals(EndpointInput(address, EndpointAuth.BASIC, Secret("me:s3cret"), listOf(header)), stored)
            awaitSet(UploadSettings.customFormat, PayloadFormat.TTS_UPLINK)
            switch("Send to my server").assertIsOff().performClick()
            awaitSet(UploadSettings.customEnabled, true)
            onNodeWithText("Save").assertIsNotEnabled()
            press("Remove header X-Run")
            press("Back")
            await("Discard your changes?")
            answer("Discard")
            await("on · mapper.example")
            assertFalse(has("t0ken"))
        }
    }

    /** What waits and does not fit the new format is given up, after a question (FDS-10.4). */
    @Test
    fun anotherFormatAsksToo() {
        prepare(van.copy(sendToCustom = true))
        runBlocking { app.endpoint.save(EndpointInput(Secret("https://mapper.example"))) }
        set(UploadSettings.customEnabled, true)
        http.onRequest = { HttpAnswer.NoAnswer("no network") }
        onScreen(size = desk) {
            runBlocking { app.open() }
            click("Start mapping")
            await("Stop mapping")
            drive()
            await("52.00000, 5.00000")
            receive(networkId = "NS_CHIRP://000013")
            drive(lat = 52.0001)
            awaitNamed("retry in")
            click("Settings")
            click("Upload")
            click("My server")
            radio("The Things Stack uplink with position").performClick()
            click("Save")
            await("Measurements that will not be sent any more: 1")
            answer("Cancel")
            awaitGone("will not be sent")
            assertEquals(PayloadFormat.INGRESS_V4, now(UploadSettings.customFormat))
        }
    }

    @Test
    fun aServerWithoutEncryptionAsksFirst() =
        onPage("Upload", "My server") {
            field("Address (URL)").performTextInput("http://pi.example:8080")
            click("Save")
            await("Connect without encryption?")
            answer("Cancel")
            awaitGone("Connect without encryption?")
            assertEquals("", runBlocking { app.endpoint.input() }.url.reveal())
            click("Save")
            answer("Do not encrypt")
            await("Profiles have a switch of their own for it")
            assertTrue(runBlocking { app.endpoint.input() }.insecureAcknowledged)
            // Accepted for this address, and not for the next one
            field("Address (URL)").performTextReplacement("http://other.example")
            click("Save")
            await("Connect without encryption?")
        }

    /** TC-UP-16, FDS-10.5: it warns first, and as long as it is on. */
    @Test
    fun whatFailsTheCheckIsSentOnlyAfterAWarning() {
        set(AppSettings.showAll, true)
        onPage("Upload", "My server") {
            val name = "Send measurements that fail the upload check"
            assertFalse(has("ttnmapper.org would reject"))
            switch(name).performClick()
            await("They use battery, data and your server’s capacity")
            answer("Cancel")
            awaitGone("They use battery")
            assertFalse(now(UploadSettings.sendFailingCheck))
            switch(name).performClick()
            answer("Send anyway")
            awaitSet(UploadSettings.sendFailingCheck, true)
            await("Sends measurements that ttnmapper.org would reject")
            set(AppSettings.showAll, false)
            await("1 more setting")
            assertTrue(has("Sends measurements that ttnmapper.org would reject"))
            switch(name).performClick()
            awaitSet(UploadSettings.sendFailingCheck, false)
            await("2 more settings")
        }
    }

    @Test
    fun aServerOfTheFileIsOnlyShown() {
        EndpointInput(Secret("https://owner.example/hook/t0ken")).fix(fixed)
        fixed[UploadSettings.customEnabled] = true
        fixed[UploadSettings.sendFailingCheck] = true
        onPage("Upload", "My server") {
            await("owner.example")
            switch("Send to my server").assertIsOn().assertIsNotEnabled()
            assertTrue(has("Sends measurements that ttnmapper.org would reject"))
            switch("Send measurements that fail").assertIsNotEnabled()
            assertFalse(has("Save") || has("Address (URL)") || has("t0ken"))
        }
    }

    /** TC-SO-05. */
    @Test
    fun theThemeCountsAtOnce() =
        onPage("Display") {
            radio("Auto").assertIsSelected()
            radio("Dark").performClick()
            awaitSet(DisplaySettings.theme, Theme.DARK)
            assertTrue(has("Auto follows this computer."))
        }

    /** TC-SO-12: how many settings each page keeps back, and none when all are to be seen. */
    @Test
    fun whatIsHiddenIsCounted() {
        val all = SettingValues(mapOf(AppSettings.showAll to true))
        for (page in SettingsPage.entries) assertEquals(0, all.hidden(page))
        assertEquals(listOf(0, 4, 2, 0, 0, 2, 0), SettingsPage.entries.map { SettingValues().hidden(it) })
    }

    /** REQ-F-200; the row itself is there on a phone only. */
    @Test
    fun theMapTurnsWhenTheUserWantsIt() =
        onScreen(size = desk) {
            val map = MapModel(app, supply)
            assertFalse(map.state.value.map.following.turns)
            set(MapSettings.turns, true)
            waitUntil(timeoutMillis = LONG) { map.state.value.map.following.turns }
        }

    /** The kiosk and the phone have no navigation to the profiles but this. */
    @Test
    fun theWayToTheProfiles() {
        prepare()
        for (isKiosk in listOf(true, false)) {
            val size = if (isKiosk) DpSize(800.dp, 480.dp) else DpSize(360.dp, 640.dp)
            onScreen(isKiosk = isKiosk, size = size) {
                if (isKiosk) press("Settings") else click("More")
                await("Show all settings")
                onNode(hasText("Profiles") and hasText("Van")).performClick()
                awaitNamed("More actions for Van")
            }
        }
    }

    /** *Back* leads from page to page, and the kiosk has nowhere to paste a copy. */
    @Test
    fun backAndTheKiosk() =
        onScreen(isKiosk = true) {
            press("Settings")
            click("Upload")
            await("id-1")
            assertFalse(has("Copy"))
            click("My server")
            await("Address (URL)")
            back.backCompleted()
            await("id-1")
            back.backCompleted()
            await("Show all settings")
        }
}
