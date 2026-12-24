// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedHttp
import nl.pe1mew.thingsmapper.testing.VirtualClock
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds

/** Sends the id of a measurement; one with fewer than four satellites fails its check. */
internal class FakeTarget(
    override val target: TargetId,
    override val networks: String? = null,
    override val format: PayloadFormat = PayloadFormat.INGRESS_V4,
) : UploadTargetPort {
    override val address: String? = "https://ttnmapper.test/up".takeIf { target == TargetId.TTNMAPPER }

    override fun check(measurement: Measurement): CheckResult =
        measurement.position?.satellites?.takeIf { it < 4 }?.let {
            CheckResult.Withheld(1, WithheldReason.SATELLITES, "$it")
        } ?: CheckResult.Pass

    override fun build(
        measurement: Measurement,
        session: Session,
        config: TargetConfig,
    ) = HttpRequest(config.url, config.headersFor(session), "text/plain", "${measurement.id.value} $format")

    override fun classify(answer: HttpAnswer) = SuccessRule.classify(answer, target == TargetId.TTNMAPPER)
}

/** The uploads with all they need, in the virtual time of a test; both targets are on. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class UploadBed(
    private val scope: TestScope,
) {
    val clock = VirtualClock(scope.testScheduler)
    val memory = MemoryStorage(clock).stores

    /** What the workers see of the queue; a test can put something in between. */
    var outbox: OutboxStore = memory.outbox
    var targets: TargetStateStore = memory.targets
    val settings = MemorySettings()
    val secrets = MemorySecrets()
    val network = ScriptedConnectivity()
    val http = ScriptedHttp()
    val endpoint = CustomEndpoint(settings, secrets)
    val diagnostics = Diagnostics(memory.events, clock)
    var ports: List<UploadTargetPort> =
        listOf(
            FakeTarget(TargetId.TTNMAPPER, "NS_TTS_V3://"),
            FakeTarget(TargetId.TTNMAPPER, "NS_CHIRP://"),
            FakeTarget(TargetId.CUSTOM),
            FakeTarget(TargetId.CUSTOM, "NS_TTS_V3://", PayloadFormat.TTS_UPLINK),
        )
    val session = exampleSession()
    val profile =
        Profile(
            ProfileId("profile-1"),
            "TTN",
            NetworkServerType.TTS_V3,
            "host",
            8883,
            contribute = true,
            sendToCustom = true,
        )

    /** What the servers answer. */
    var onTtnMapper: suspend (String) -> HttpAnswer = { uploadAnswer(200, """{"success":true}""") }
    var onCustom: suspend (String) -> HttpAnswer = { uploadAnswer(200) }

    /** The measurements in the requests, with the time since the start. */
    val toTtnMapper = mutableListOf<Pair<String, Duration>>()
    val toCustom = mutableListOf<Pair<String, Duration>>()
    lateinit var rules: UploadRules
        private set
    lateinit var workers: UploadWorkers
        private set
    lateinit var choices: UploadChoices
        private set
    private var running: Job? = null
    private var stored = 0

    val time: Duration get() = clock.time - EXAMPLE_START
    val ttnMapper: UploadStatus get() = workers.status.getValue(TargetId.TTNMAPPER).value
    val custom: UploadStatus get() = workers.status.getValue(TargetId.CUSTOM).value

    init {
        http.onRequest = { request ->
            val id = request.body.substringBefore(' ')
            if ("ttnmapper" in request.url.reveal()) {
                toTtnMapper += id to time
                onTtnMapper(id)
            } else {
                toCustom += id to time
                onCustom(id)
            }
        }
    }

    suspend fun prepare() {
        memory.profiles.save(profile)
        memory.sessions.start(session)
        settings.set(UploadSettings.consent, true)
        settings.set(UploadSettings.customEnabled, true)
        endpoint.save(EndpointInput(Secret("https://example.test/up")))
        restart()
    }

    /** Ends the app without a word, and starts it again. */
    suspend fun restart() {
        running?.cancelAndJoin()
        memory.outbox.recover(ports.map { it.target }.toSet())
        val job = Job(scope.backgroundScope.coroutineContext.job)
        running = job
        rules = UploadRules(ports, settings, memory.profiles, endpoint)
        workers =
            UploadWorkers(
                UploadServices(sessionStores(), targets, http, network, diagnostics, clock),
                rules,
                CoroutineScope(scope.backgroundScope.coroutineContext + job),
            )
        choices = UploadChoices(rules, settings, memory.profiles, memory.outbox, workers)
        workers.start()
        scope.runCurrent()
    }

    /** Stores measurements, one received after the other, with the items of the rules; returns their ids. */
    suspend fun store(
        number: Int = 1,
        networkId: String? = "NS_TTS_V3://ttn@000013",
        satellites: Int = 9,
        session: Session = this.session,
    ): List<String> {
        val ids =
            List(number) {
                val measurement =
                    exampleMeasurement(
                        "m$stored",
                        session.id.value,
                        seconds = stored++,
                        position = examplePosition().copy(satellites = satellites),
                    ).copy(networkId = networkId, receivedAt = clock.time + (stored - 1000).microseconds)
                val items = rules.finalItems(measurement, session)
                memory.measurements.storeUplink(StoredUplink(measurement, emptyList(), items))
                measurement.id.value
            }
        workers.wake()
        scope.runCurrent()
        return ids
    }

    fun pass(time: Duration) {
        scope.advanceTimeBy(time)
        scope.runCurrent()
    }

    fun settle() = scope.runCurrent()

    /** Something that happens while the workers are busy. */
    fun later(block: suspend () -> Unit) {
        scope.backgroundScope.launch { block() }
    }

    /** More workers on the same stores, which are not started. */
    fun otherWorkers() =
        UploadWorkers(
            UploadServices(sessionStores(), targets, http, network, diagnostics, clock),
            rules,
            scope.backgroundScope,
        )

    private fun sessionStores() =
        SessionStores(memory.sessions, memory.measurements, memory.fixes, outbox, memory.profiles)

    suspend fun items(
        target: TargetId,
        session: SessionId = this.session.id,
    ): Map<OutboxState, Int> =
        memory.sessions
            .summary(session)
            .first()
            ?.uploads
            ?.get(target)
            .orEmpty()
            .mapValues { it.value.toInt() }

    suspend fun log(): List<String> =
        memory.events
            .events()
            .first()
            .filter { it.kind == EventKind.UPLOAD }
            .map { it.message }
}

internal fun onUploads(test: suspend UploadBed.() -> Unit): TestResult =
    runTest {
        UploadBed(this).run {
            prepare()
            test()
        }
    }

internal suspend fun never(): HttpAnswer = awaitCancellation()

internal val confirmed = uploadAnswer(200, """{"success":true}""")
