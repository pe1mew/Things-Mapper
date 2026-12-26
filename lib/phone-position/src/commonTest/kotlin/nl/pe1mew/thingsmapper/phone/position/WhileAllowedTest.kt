// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.phone.position

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the sources of a phone have in common (TC-PO-07). */
@OptIn(ExperimentalCoroutinesApi::class)
class WhileAllowedTest {
    private var isAllowed = false
    private var listening = 0

    private fun TestScope.source() =
        object : WhileAllowed(StandardTestDispatcher(testScheduler), { isAllowed }) {
            override suspend fun listen() {
                listening++
                tell(null)
                try {
                    awaitCancellation()
                } finally {
                    listening--
                }
            }
        }

    @Test
    fun waitsForThePermission() =
        runTest {
            val source = source()
            source.start()
            runCurrent()
            assertEquals(SourceStatus.Unavailable(SourceProblem.NO_PERMISSION), source.status.value)
            assertEquals(0, listening)
            isAllowed = true
            advanceTimeBy(1_001)
            assertEquals(SourceStatus.Running, source.status.value)
            source.stop()
            assertEquals(0, listening)
            assertEquals(SourceStatus.Stopped, source.status.value)
        }

    @Test
    fun startsOnlyOnce() =
        runTest {
            isAllowed = true
            val source = source()
            repeat(2) { source.start() }
            runCurrent()
            assertEquals(1, listening)
            source.stop()
            source.start()
            runCurrent()
            assertEquals(1, listening)
            source.stop()
        }
}
