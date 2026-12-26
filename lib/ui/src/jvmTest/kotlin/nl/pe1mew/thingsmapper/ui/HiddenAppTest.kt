// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** A phone whose user has gone to another app or has switched the screen off (FDS-2.3, REQ-NF-007). */
@OptIn(ExperimentalTestApi::class)
class HiddenAppTest : MapperOnScreen() {
    private val window =
        object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }

    private val receiver get() = receivers.sources.getValue(ReceiverPort("/dev/one"))

    init {
        owner = window
        window.lifecycle.currentState = Lifecycle.State.RESUMED
    }

    /** The user has read before the first question of the phone that the app does this. */
    @Test
    fun withoutASessionTheReceiverStops() {
        prepare()
        onScreen {
            awaitReceiver(SourceStatus.Running)
            window.lifecycle.currentState = Lifecycle.State.CREATED
            waitUntil(timeoutMillis = 2 * LONG) { receiver.status.value == SourceStatus.Stopped }
            window.lifecycle.currentState = Lifecycle.State.RESUMED
            awaitReceiver(SourceStatus.Running)
        }
    }

    @Test
    fun aSessionGoesOn() {
        prepare()
        onScreen {
            awaitNamed("Van, ready")
            press("Start")
            awaitNamed("Stop")
            drive()
            window.lifecycle.currentState = Lifecycle.State.CREATED
            // Longer than the screens wait for the user to come back
            runBlocking { delay(LONG + 1000) }
            assertEquals(SourceStatus.Running, receiver.status.value)
            receive()
            window.lifecycle.currentState = Lifecycle.State.RESUMED
            awaitNamed("−112 dBm")
        }
    }
}
