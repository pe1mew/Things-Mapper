// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.TransportProblem
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the notification of a phone says (TC-SE-02, TC-SE-04). */
@OptIn(ExperimentalTestApi::class)
class SessionStatusTest : MapperOnScreen() {
    private val told = CopyOnWriteArrayList<SessionStatus?>()
    private val listener = CoroutineScope(Dispatchers.Default)

    @AfterTest
    fun stopListening() = listener.cancel()

    private fun listening(test: ComposeUiTest.() -> Unit) =
        onScreen {
            listener.launch { app.sessionStatus().collect(told::add) }
            awaitNamed("ready")
            waitUntil(timeoutMillis = LONG) { told.isNotEmpty() }
            test()
        }

    private fun ComposeUiTest.awaitTold(
        title: String,
        text: String,
    ): SessionStatus {
        waitUntil("$title / $text", LONG) { told.last()?.let { it.title == title && it.text == text } == true }
        return checkNotNull(told.last())
    }

    @Test
    fun followsASessionFromStartToStop() {
        prepare()
        listening {
            assertEquals(listOf<SessionStatus?>(null), told.toList())
            press("Start")
            assertNull(awaitTold("Mapping", "connected · searching position").lastPacket)
            drive()
            awaitTold("Mapping", "connected · position good")
            receive()
            val one = awaitTold("Mapping · 1 packet", "connected · position good")
            // The number may be one step ahead of the time
            waitUntil(timeoutMillis = LONG) { told.last()?.lastPacket != null }
            assertTrue(one.canStop && one.usesPosition)
            receive()
            awaitTold("Mapping · 2 packets", "connected · position good")
            waitForIdle()
            // No metres and no ages: the same words are no new notification
            val count = told.size
            drive(52.001)
            drive(52.002)
            waitForIdle()
            assertEquals(count, told.size)
            press("Stop")
            waitUntil(timeoutMillis = LONG) { told.last() == null }
            assertFalse(told.any { it?.title == "" || it?.text == "" })
        }
    }

    @Test
    fun saysThatTheConnectionIsLost() {
        prepare()
        listening {
            press("Start")
            drive()
            awaitTold("Mapping", "connected · position good")
            network.links
                .single()
                .state.value = LinkState.Backoff(LinkError.Transport(TransportProblem.TIMEOUT, "no answer"), 2)
            awaitTold("Mapping", "reconnecting 2 · position good")
        }
    }

    @Test
    fun aNodeWithGpsNeedsNoPositionOfThePhone() {
        prepare(van.copy(deviceIds = listOf("node-1")).withMode("node-1", NodeMode(PositionMode.NODE, true)))
        listening {
            press("Start")
            assertFalse(awaitTold("Mapping", "connected · position from node").usesPosition)
        }
    }

    @Test
    fun aFixedPositionIsNamed() {
        prepare()
        runBlocking {
            settings.set(ReceiverSettings.source, ReceiverSettings.MANUAL)
            settings.set(ReceiverSettings.latitude, 52.0)
            settings.set(ReceiverSettings.longitude, 5.0)
        }
        listening {
            press("Start")
            awaitTold("Mapping", "connected · fixed position")
        }
    }
}
