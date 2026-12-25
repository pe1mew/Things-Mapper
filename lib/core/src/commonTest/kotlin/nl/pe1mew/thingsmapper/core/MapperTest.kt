// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MapperTest {
    @Test
    fun mapsAndUploadsWithTheProfileTheKeyAndTheReceiverOfTheSettings() =
        onMapper {
            prepare()
            stored.set(UploadSettings.consent, true)
            app.open()
            assertNull(app.start())
            pass()
            assertIs<SessionState.Running>(app.sessions.state.value)
            assertEquals(listOf(Secret("a-long-key")), network.secrets)
            assertEquals(
                listOf("node-1"),
                network.links
                    .single()
                    .config
                    ?.topics,
            )

            receiver("/dev/one").fixes.tryEmit(fix(0.0))
            pass(1.seconds)
            val uplink = uplink(listOf(reception(-90.0)), NodePosition.Missing(NoPositionReason.NOT_DECODED), at(1))
            network.links.single().deliver(network.adapter.message("node-1", ParseResult.Parsed(uplink), clock.now()))
            pass()
            receiver("/dev/one").fixes.tryEmit(fix(2.0))
            pass(5.seconds)
            assertEquals(1, measurements().size)
            assertEquals(1, http.requests.size)

            app.sessions.stop()
            assertIs<SessionState.Idle>(app.sessions.state.value)
            with(session()) {
                assertEquals("Van", profileName)
                assertEquals(InstallationId("id-1"), installationId)
                assertEquals("linux", platform)
                assertEquals("1.2.3", appVersion)
                assertEquals("ThingsMapper/1.2.3 (linux; Debian 12)", userAgent)
                assertNull(experimentName)
            }
        }

    @Test
    fun theLastPacketStaysTheLastWhenAnEarlierOneGetsItsPlace() =
        onMapper {
            prepare()
            app.start()
            pass()

            suspend fun deliver(seconds: Int) {
                pass(1.seconds)
                val message = ParseResult.Parsed(uplink(receptionTime = at(seconds)))
                network.links.single().deliver(network.adapter.message("node-1", message, clock.now()))
                pass()
            }
            receiver("/dev/one").fixes.tryEmit(fix(0.0))
            deliver(1)
            val first = app.last.value?.measurement
            deliver(2)
            val second = app.last.value?.measurement
            assertNotEquals(first?.id, second?.id)
            receiver("/dev/one").fixes.tryEmit(fix(1.5))
            pass()
            assertNotEquals(first, measurements().single { it.id == first?.id })
            assertEquals(
                second?.id,
                app.last.value
                    ?.measurement
                    ?.id,
            )
            assertEquals(1.seconds, app.last.value?.let { pass(1.seconds).run { app.ageOf(it) } })
        }

    @Test
    fun saysWhatIsMissingAndStartsNothing() {
        fun missing(
            expected: StartProblem,
            change: suspend MapperBed.() -> Unit,
        ) = onMapper {
            prepare()
            change()
            app.open()
            assertEquals(expected, app.start())
            pass()
            assertIs<SessionState.Idle>(app.sessions.state.value)
            assertTrue(network.links.isEmpty())
            assertTrue(
                stores.sessions
                    .sessions()
                    .first()
                    .isEmpty(),
            )
        }
        missing(StartProblem.NO_PROFILE) { stores.profiles.delete(profile.id) }
        missing(StartProblem.NO_NODE) { stores.profiles.save(profile.copy(deviceIds = emptyList())) }
        missing(StartProblem.NOT_IN_BUILD) { modules = modules - network }
        missing(StartProblem.NO_SECRET) { secrets.delete(SecretRef("key")) }
        missing(StartProblem.NO_SECRET) { stores.profiles.save(profile.copy(secretRef = null)) }
        missing(StartProblem.NO_POSITION_SOURCE) { stored.set(ReceiverSettings.source, "") }
        missing(StartProblem.NO_POSITION_SOURCE) { stored.set(ReceiverSettings.port, "") }
        missing(StartProblem.NO_POSITION_SOURCE) { stored.set(ReceiverSettings.source, "position-other") }
        missing(StartProblem.NO_POSITION_SOURCE) { stored.set(ReceiverSettings.source, ReceiverSettings.MANUAL) }
        missing(StartProblem.NO_POSITION_SOURCE) {
            stored.set(ReceiverSettings.source, ReceiverSettings.MANUAL)
            stored.set(ReceiverSettings.latitude, 91.0)
            stored.set(ReceiverSettings.longitude, 5.0)
        }
    }

    @Test
    fun aNodeWithAPositionOfItsOwnNeedsNoReceiver() =
        onMapper {
            prepare(profile.withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true)))
            stored.set(ReceiverSettings.source, "")
            assertNull(app.start())
        }

    @Test
    fun allNodesOfAnApplicationNeedNoChoiceAndAServerWithoutLoginNoSecret() =
        onMapper {
            val open = ScriptedNetwork(needsSecret = false)
            modules = listOf(open, receivers)
            prepare(profile.copy(allNodes = true, deviceIds = emptyList(), secretRef = null))
            assertNull(app.start())
            assertEquals(listOf(Secret("")), open.secrets)
        }

    @Test
    fun theChosenProfileIsActiveOrElseTheFirst() =
        onMapper {
            assertNull(app.activeProfile.first())
            stores.profiles.save(profile)
            stores.profiles.save(profile.copy(id = ProfileId("p2"), name = "Bike"))
            stored.set(AppSettings.activeProfile, "p2")
            assertEquals("Bike", app.activeProfile.first()?.name)
            stored.set(AppSettings.activeProfile, "gone")
            assertEquals("Van", app.activeProfile.first()?.name)
        }

    @Test
    fun twoStartsAtOnceMakeOneSession() =
        onMapper {
            prepare()
            later { app.start() }
            later { app.start() }
            pass()
            assertNull(app.start())
            assertEquals(1, network.links.size)
        }

    @Test
    fun anExperimentIsForOneSession() =
        onMapper {
            prepare()
            stored.set(MappingSettings.isExperiment, true)
            app.start()
            pass()
            assertEquals("experiment_id-1", session().experimentName)
            assertFalse(stored.observe(MappingSettings.isExperiment).value)
            app.sessions.stop()

            pass(1.minutes)
            app.start()
            pass()
            assertNull(session().experimentName)
        }

    @Test
    fun anExperimentOfTheProvisioningFileIsForEverySession() =
        onMapper {
            prepare()
            fixed[MappingSettings.isExperiment] = true
            fixed[MappingSettings.experimentName] = "antenna"
            repeat(2) {
                app.start()
                pass()
                assertEquals("antenna", session().experimentName)
                app.sessions.stop()
                pass(1.minutes)
            }
        }

    @Test
    fun closesWhatAnInterruptionHasLeftBeforeTheUploadsStart() =
        onMapper {
            prepare(profile.copy(id = exampleSession().profileId ?: profile.id))
            stored.set(UploadSettings.consent, true)
            stores.sessions.start(exampleSession())
            stores.store(
                exampleMeasurement("m1"),
                OutboxItem(MeasurementId("m1"), TargetId.TTNMAPPER, OutboxState.PENDING, start),
            )
            val recovery = app.open()
            assertEquals(1, idsAsked)
            assertEquals(1, recovery.sessions.single().waiting)
            assertEquals(SessionEnd.INTERRUPTED, session().endedBy)
            assertTrue(log().any { it.startsWith("SESSION Interrupted") })
            pass(1.seconds)
            assertEquals(1, http.requests.size)
        }

    /** Also when the app could end the session in order, because the system asked it to. */
    @Test
    fun tellsOfEveryInterruptionOnce() =
        onMapper {
            prepare()

            suspend fun told() = app.open().sessions.map { it.session }
            app.start()
            pass()
            app.sessions.interrupt()
            assertEquals(listOf(session().id), told())
            assertEquals(emptyList(), told())

            pass(1.minutes)
            app.start()
            pass()
            app.sessions.stop()
            assertEquals(emptyList(), told())

            pass(1.minutes)
            stores.sessions.start(exampleSession("crashed").copy(startedAt = clock.now()))
            assertEquals(listOf(SessionId("crashed")), told())
            assertEquals(emptyList(), told())
        }

    @Test
    fun aSecretThatWasUsedStaysOutOfTheDiagnostics() =
        onMapper {
            prepare()
            app.start()
            app.diagnostics.record(EventType.SETTINGS_FILE, "the server says: a-long-key is unknown")
            assertTrue(log().any { it == "APP Settings file: the server says: *** is unknown" }, "${log()}")
        }

    @Test
    fun theReceiverIsClosedWhenTheSessionEnds() =
        onMapper {
            prepare()
            app.start()
            pass()
            assertEquals(SourceStatus.Running, receiver("/dev/one").status.value)
            app.sessions.stop()
            pass()
            assertEquals(SourceStatus.Stopped, receiver("/dev/one").status.value)
        }

    @Test
    fun aServerLearnsNoCharactersThatBreakAHeader() {
        val app = AppInfo("1.0", "linux", "Caf\u00e9 (OS); 12\n", start)
        assertEquals("ThingsMapper/1.0 (linux; Caf OS 12)", app.userAgent)
        assertNotEquals(app.userAgent, app.copy(version = "2.0").userAgent)
    }
}
