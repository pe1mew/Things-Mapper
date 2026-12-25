// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.ScriptedCertificates
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedHttp
import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.VirtualClock
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class FakeUploadModule : UploadTargetModule {
    override val id = InterfaceId("target-fake")
    override val port = FakeTarget(TargetId.TTNMAPPER)
}

/** The application on stand-ins for everything outside it, in the virtual time of a test. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class MapperBed(
    private val scope: TestScope,
) {
    val clock = VirtualClock(scope.testScheduler)
    val stores = MemoryStorage(clock).stores
    val stored = MemorySettings()
    val fixed = FixedValues()
    val secrets = MemorySecrets()
    val http = ScriptedHttp()
    val network = ScriptedNetwork()
    val receivers = ScriptedReceivers()
    var modules: List<InterfaceModule> = listOf(network, receivers, FakeUploadModule())
    var idsAsked = 0
    val profile =
        Profile(
            ProfileId("p1"),
            "Van",
            NetworkServerType.TTS_V3,
            "host",
            8883,
            deviceIds = listOf("node-1"),
            secretRef = SecretRef("key"),
        )
    val app: Mapper by lazy {
        val installation =
            object : InstallationIdStore {
                override suspend fun get() = InstallationId("id-1").also { idsAsked++ }
            }
        http.onRequest = { uploadAnswer(200, """{"success":true}""") }
        Mapper(
            AppInfo("1.2.3", "linux", "Debian 12", start),
            modules,
            MapperStores(
                stores.run { SessionStores(sessions, measurements, fixes, outbox, profiles) },
                stores.targets,
                stores.events,
            ),
            MapperNetwork(ScriptedTransport(), http, ScriptedConnectivity(), ScriptedCertificates),
            MapperDevice(fixed.over(stored), fixed.over(secrets), installation, clock),
            scope.backgroundScope,
        )
    }

    /** All that a session needs. */
    suspend fun prepare(profile: Profile = this.profile) {
        stores.profiles.save(profile)
        secrets.put(SecretRef("key"), Secret("a-long-key"))
        useReceiver("/dev/one")
    }

    suspend fun useReceiver(port: String) {
        stored.set(ReceiverSettings.source, "position-fake")
        stored.set(ReceiverSettings.port, port)
    }

    fun receiver(port: String): ScriptedPositionSource = receivers.sources.getValue(ReceiverPort(port))

    fun pass(time: Duration = 0.seconds) {
        scope.advanceTimeBy(time)
        scope.runCurrent()
    }

    fun later(block: suspend () -> Unit) {
        scope.backgroundScope.launch { block() }
        scope.runCurrent()
    }

    suspend fun session(): Session =
        stores.sessions
            .sessions()
            .first()
            .maxBy { it.startedAt }

    suspend fun measurements(): List<Measurement> = stores.measurements.measurements(session().id).toList()

    suspend fun log(): List<String> =
        stores.events
            .events()
            .first()
            .map { "${it.kind} ${it.message}" }
}

internal fun onMapper(test: suspend MapperBed.() -> Unit): TestResult = runTest { MapperBed(this).test() }
