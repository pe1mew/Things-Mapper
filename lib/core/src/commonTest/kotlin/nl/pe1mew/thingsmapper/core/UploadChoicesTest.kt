// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** What the user switches on and off (FDS-10.1, FDS-10.2, FDS-10.5). */
class UploadChoicesTest {
    /** TC-UP-03. */
    @Test
    fun nothingIsQueuedWithoutConsent(): TestResult =
        onUploads {
            network.change(null)

            suspend fun queued(vararg changes: UploadChange): Set<TargetId> {
                changes.forEach { choices.make(it) }
                val before = TargetId.entries.associateWith { items(it).values.sum() }
                store()
                return TargetId.entries.filter { items(it).values.sum() > before.getValue(it) }.toSet()
            }
            val both = setOf(TargetId.TTNMAPPER, TargetId.CUSTOM)
            assertEquals(both, queued())
            assertEquals(setOf(TargetId.CUSTOM), queued(UploadChange.Consent(false)))
            assertEquals(both, queued(UploadChange.Consent(true)))
            assertEquals(setOf(TargetId.CUSTOM), queued(UploadChange.Contribute(profile.id, false)))
            assertEquals(emptySet(), queued(UploadChange.SendToCustom(profile.id, false)))
            assertEquals(
                setOf(TargetId.TTNMAPPER),
                queued(UploadChange.Contribute(profile.id, true), UploadChange.CustomEndpointOn(false)),
            )
            val other =
                Profile(
                    ProfileId("other"),
                    "x",
                    NetworkServerType.TTS_V3,
                    "h",
                    1,
                    contribute = true,
                    sendToCustom = false,
                )
            memory.profiles.save(other)
            choices.make(UploadChange.CustomEndpointOn(true))
            val session = exampleSession("s2", profile = "other")
            memory.sessions.start(session)
            store(session = session)
            assertEquals(
                setOf(TargetId.TTNMAPPER),
                TargetId.entries.filter { items(it, session.id).isNotEmpty() }.toSet(),
            )
        }

    /** Nothing is on before the user has said so. */
    @Test
    fun allUploadsAreOffAtFirst() {
        assertEquals(false, UploadSettings.consent.default)
        assertEquals(false, UploadSettings.customEnabled.default)
        assertEquals(false, UploadSettings.sendFailingCheck.default)
    }

    /** TC-UP-26. */
    @Test
    fun switchingOffGivesUpWhatWaits(): TestResult =
        onUploads {
            val answer = CompletableDeferred<HttpAnswer>()
            onCustom = { if (it == "m0") answer.await() else uploadAnswer(500) }
            onTtnMapper = { uploadAnswer(500) }
            store(5)
            val off = UploadChange.CustomEndpointOn(false)
            assertEquals(4, choices.givesUp(off))
            assertEquals(0, choices.givesUp(UploadChange.CustomEndpointOn(true)))
            assertEquals(5, choices.givesUp(UploadChange.Consent(false)))
            assertEquals(
                mapOf(OutboxState.IN_FLIGHT to 1, OutboxState.RETRY to 1, OutboxState.PENDING to 3),
                items(TargetId.CUSTOM),
            )
            choices.make(off)
            // The request under way is completed
            answer.complete(uploadAnswer(200))
            settle()
            assertEquals(mapOf(OutboxState.DONE to 1, OutboxState.DISCARDED to 4), items(TargetId.CUSTOM))
            val sent = toCustom.size
            choices.make(UploadChange.CustomEndpointOn(true))
            pass(3.hours)
            assertEquals(sent, toCustom.size)
            assertEquals(null, items(TargetId.TTNMAPPER)[OutboxState.DISCARDED])
        }

    /** TC-UP-26: the request under way fails after the switch, so nothing is left that waits. */
    @Test
    fun aFailureAfterTheSwitchIsGivenUp(): TestResult =
        onUploads {
            val answer = CompletableDeferred<HttpAnswer>()
            onCustom = { answer.await() }
            store()
            choices.make(UploadChange.SendToCustom(profile.id, false))
            answer.complete(uploadAnswer(500))
            settle()
            assertEquals(mapOf(OutboxState.DISCARDED to 1), items(TargetId.CUSTOM))
        }

    /** TC-UP-16. */
    @Test
    fun whatFailsTheCheckIsNotSent(): TestResult =
        onUploads {
            store(2, satellites = 3)
            store()
            choices.retryNow(TargetId.CUSTOM, session.id)
            restart()
            pass(3.hours)
            assertEquals(listOf("m2"), toCustom.map { it.first })
            assertEquals(listOf("m2"), toTtnMapper.map { it.first })
            assertEquals(mapOf(OutboxState.WITHHELD to 2, OutboxState.DONE to 1), items(TargetId.CUSTOM))
            assertEquals(0, choices.againCount(summary()))
        }

    /** TC-UP-16: the override is for what comes after it, and only for the custom endpoint. */
    @Test
    fun theOverrideSendsItToTheServerOfTheUser(): TestResult =
        onUploads {
            store(satellites = 3)
            choices.make(UploadChange.SendFailing(true))
            store(satellites = 3)
            assertEquals(listOf("m1"), toCustom.map { it.first })
            assertEquals(emptyList(), toTtnMapper)
            assertEquals(mapOf(OutboxState.WITHHELD to 1, OutboxState.DONE to 1), items(TargetId.CUSTOM))
            assertEquals(mapOf(OutboxState.WITHHELD to 2), items(TargetId.TTNMAPPER))
            val answer = CompletableDeferred<HttpAnswer>()
            onCustom = { if (it == "m2") answer.await() else uploadAnswer(500) }
            store(3, satellites = 3)
            store()
            assertEquals(0, choices.givesUp(UploadChange.SendFailing(false)))
            choices.make(UploadChange.SendFailing(false))
            answer.complete(uploadAnswer(500))
            settle()
            toCustom.clear()
            onCustom = { uploadAnswer(200) }
            pass(3.hours)
            choices.uploadAgain(session)
            pass(3.hours)
            assertEquals(listOf("m5"), toCustom.map { it.first })
            assertEquals(mapOf(OutboxState.WITHHELD to 4, OutboxState.DONE to 2), items(TargetId.CUSTOM))
        }

    /** Also when the app ended between the switch and the queue. */
    @Test
    fun theQueueFollowsTheOverride(): TestResult =
        onUploads {
            choices.make(UploadChange.SendFailing(true))
            network.change(null)
            store(satellites = 3)
            assertEquals(mapOf(OutboxState.PENDING to 1), items(TargetId.CUSTOM))
            choices.make(UploadChange.SendFailing(false))
            assertEquals(mapOf(OutboxState.WITHHELD to 1), items(TargetId.CUSTOM))
            choices.make(UploadChange.SendFailing(true))
            store(satellites = 3)
            settings.set(UploadSettings.sendFailingCheck, false)
            network.change(NetworkKind.WIFI)
            settle()
            assertEquals(mapOf(OutboxState.WITHHELD to 2), items(TargetId.CUSTOM))
            assertEquals(emptyList(), toCustom)
        }

    /** TC-UP-08. */
    @Test
    fun anotherFormatHoldsForWhatWaits(): TestResult =
        onUploads {
            network.change(null)
            store(2)
            store(networkId = "NS_CHIRP://x")
            store(networkId = null)
            val change = UploadChange.Format(PayloadFormat.TTS_UPLINK)
            assertEquals(2, choices.givesUp(change))
            choices.make(change)
            store(networkId = "NS_CHIRP://x")
            network.change(NetworkKind.WIFI)
            settle()
            val bodies = http.requests.map { it.body }.filter { "TTS_UPLINK" in it }
            assertEquals(listOf("m0 TTS_UPLINK", "m1 TTS_UPLINK"), bodies)
            assertEquals(mapOf(OutboxState.DONE to 2, OutboxState.DISCARDED to 2), items(TargetId.CUSTOM))
            // ttnmapper.org has no use for a measurement of an unknown network
            assertEquals(mapOf(OutboxState.DONE to 4), items(TargetId.TTNMAPPER))
        }

    /** TC-UP-27. */
    @Test
    fun uploadAgainIsForWhatWasNotSent(): TestResult =
        onUploads {
            store(satellites = 3)
            store()
            onCustom = { if (it == "m2") uploadAnswer(400) else uploadAnswer(500) }
            store(2)
            memory.outbox.discard(DiscardScope.Everything)
            pass(3.hours)
            onCustom = { uploadAnswer(200) }
            toCustom.clear()
            assertEquals(2, choices.againCount(summary()))
            choices.make(UploadChange.CustomEndpointOn(false))
            assertEquals(0, choices.againCount(summary()))
            assertEquals(0, choices.uploadAgain(session))
            choices.make(UploadChange.CustomEndpointOn(true))
            assertEquals(2, choices.uploadAgain(session))
            pass(1.seconds)
            assertEquals(listOf("m2", "m3"), toCustom.map { it.first })
            assertEquals(0, choices.againCount(summary()))
        }

    /** *Retry now* takes what has expired too, and ends the pause. */
    @Test
    fun retryNowTriesEverything(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(400) }
            store()
            onCustom = { uploadAnswer(404) }
            store(2)
            pass(1.hours)
            onCustom = { uploadAnswer(200) }
            choices.retryNow(TargetId.CUSTOM, session.id)
            settle()
            assertEquals(mapOf(OutboxState.DONE to 3), items(TargetId.CUSTOM))
        }

    @Test
    fun discardLeavesTheTargetOn(): TestResult =
        onUploads {
            onCustom = { uploadAnswer(500) }
            store(3)
            assertEquals(3, choices.discard(TargetId.CUSTOM))
            settle()
            assertEquals(UploadActivity.IDLE, custom.activity)
            onCustom = { uploadAnswer(200) }
            store()
            pass(1.hours)
            assertEquals(mapOf(OutboxState.DISCARDED to 3, OutboxState.DONE to 1), items(TargetId.CUSTOM))
        }

    /** TC-UP-23: a build without ttnmapper.org has no switch, rule or worker for it. */
    @Test
    fun aBuildWithoutTheTargetDoesNotKnowIt(): TestResult =
        onUploads {
            ports = ports.filter { it.target != TargetId.TTNMAPPER }
            restart()
            store()
            assertEquals(setOf(TargetId.CUSTOM), workers.status.keys)
            assertEquals(false, rules.isOn(TargetId.TTNMAPPER))
            assertTrue(items(TargetId.TTNMAPPER).isEmpty())
            assertEquals(emptyList(), toTtnMapper)
        }

    /** A profile that was deleted has no switch that says yes. */
    @Test
    fun withoutItsProfileNothingIsSent(): TestResult =
        onUploads {
            network.change(null)
            store()
            memory.profiles.delete(profile.id)
            network.change(NetworkKind.WIFI)
            settle()
            assertEquals(0, http.requests.size)
            assertEquals(mapOf(OutboxState.DISCARDED to 1), items(TargetId.CUSTOM))
        }

    private suspend fun UploadBed.summary() = checkNotNull(memory.sessions.summary(session.id).first())
}
