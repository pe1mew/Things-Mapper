// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FDS-2.1 and FDS-10.2: what the app tells after *Stop*. */
@OptIn(ExperimentalTestApi::class)
class EndedSessionTest : MapperOnScreen() {
    private fun ComposeUiTest.gone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    private fun ComposeUiTest.start() {
        awaitNamed("Van, ready")
        press("Start")
        awaitNamed("Van, connected")
    }

    @Test
    fun aSummaryShowsAfterAStopUntilItIsClosed() {
        prepare(van.withOwnPosition("node-1"))
        onScreen {
            start()
            onAllNodesWithText("Mapping stopped").assertCountEquals(0)
            // Without a position, and then two on the way
            receive()
            receive(nodePosition = NodePosition.Found(52.0, 5.0))
            receive(heard("gw-2"), nodePosition = NodePosition.Found(52.002, 5.0))
            await("222 m")
            press("Stop")
            await("Mapping stopped")
            await("3 packets (1 without position)")
            await(" · 222 m · 2 GW")
            // Nothing was meant for a server
            onAllNodesWithText("sent", substring = true).assertCountEquals(0)
            onNodeWithText("Drive").performClick()
            await("BEST RSSI")
            assertTrue(has(" · 222 m · 2 GW"))
            press("Close")
            gone("Mapping stopped")
            onNodeWithText("Map").performClick()
            waitForIdle()
            onAllNodesWithText("Mapping stopped").assertCountEquals(0)
        }
    }

    @Test
    fun aNewStartTakesTheSummaryAway() {
        prepare()
        onScreen {
            start()
            press("Stop")
            await("0 packets")
            start()
            onAllNodesWithText("Mapping stopped").assertCountEquals(0)
            press("Stop")
            await("Mapping stopped")
            // Closing it is for this session only
            press("Close")
            gone("Mapping stopped")
            start()
            press("Stop")
            await("Mapping stopped")
        }
    }

    @Test
    fun whatWasNotSentCanBeSentAgain() {
        prepare(van.copy(contribute = true))
        runBlocking { settings.set(UploadSettings.consent, true) }
        http.onRequest = { HttpAnswer.NoAnswer("no network") }
        onScreen {
            runBlocking { app.open() }
            start()
            drive()
            receive()
            drive(lat = 52.0001)
            awaitNamed("retry in")
            press("Stop")
            await("What was not sent is kept on this computer.")
            onNodeWithText("Upload again (1)").assertExists()
            // Nothing that is switched off is offered
            runBlocking { settings.set(UploadSettings.consent, false) }
            gone("Upload again")
            runBlocking { settings.set(UploadSettings.consent, true) }
            await("Upload again (1)")
            val before = http.requests.size
            http.onRequest = { uploadAnswer(200, """{"success":true}""") }
            waitForIdle()
            assertEquals(before, http.requests.size)
            onNodeWithText("Upload again (1)").performClick()
            await("1 sent")
            gone("What was not sent")
            onNodeWithContentDescription("Close").assertExists()
        }
    }
}
