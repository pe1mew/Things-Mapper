// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.seconds

/** FDS-13.2. */
class BugReportTest {
    private val hidden = listOf("a-long-key", "/hook/t0ken", "b34rer", "k3y-value")

    private suspend fun MapperBed.report(withMessages: Boolean = false) =
        app.bugReport(listOf("log.level = DEBUG", "something with a-long-key"), withMessages)

    private suspend fun MapperBed.mapWithSecrets() {
        prepare()
        app.endpoint.save(
            EndpointInput(
                Secret("https://example.test/hook/t0ken"),
                EndpointAuth.BEARER,
                Secret("b34rer"),
                listOf(HttpHeader("X-Key", Secret("k3y-value"))),
            ),
        )
        app.endpoint.read()?.headersFor(exampleSession())
        app.open()
        app.start()
        pass(1.seconds)
        receiver("/dev/one").fixes.tryEmit(fix(1.0, lat = 51.98765, lon = 5.12345))
        pass()
    }

    private suspend fun MapperBed.receive(result: ParseResult) {
        network.links.single().deliver(network.adapter.message("node-1", result, clock.now()))
        pass(1.seconds)
    }

    /** TC-DS-02. */
    @Test
    fun hasNoSecretInAnyFile(): TestResult =
        onMapper {
            mapWithSecrets()
            hidden.forEach { app.diagnostics.record(EventType.LINK_RETRY, "the server says $it") }
            receive(ParseResult.Error(ParseError.NOT_JSON, "broken a-long-key"))
            val files = report(withMessages = true)
            assertEquals(listOf("report.txt", "events.log", "messages.json"), files.map { it.name })
            for (file in files) hidden.forEach { assertFalse(it in file.text, "$it in ${file.name}: ${file.text}") }
            assertContains(files[1].text, "link Tries again: the server says ***")
            assertContains(files[2].text, "broken ***")
        }

    @Test
    fun aMessageLosesItsSecretsToo() {
        val diagnostics =
            Diagnostics(MemoryStorage(TestClock()).stores.events, TestClock()) { it.replace("k3y", "***") }
        repeat(22) { diagnostics.keep(RawMessage("v3/k3y", "$it k3y".encodeToByteArray(), start)) }
        val kept = diagnostics.messages()
        assertEquals((2..21).map { "$it ***" }, kept.map { it.text })
        assertEquals(setOf<String?>("v3/***"), kept.map { it.topic }.toSet())
    }

    /** The messages tell where the user was, and the report says so nowhere else. */
    @Test
    fun saysNothingOfThePlaceByItself(): TestResult =
        onMapper {
            mapWithSecrets()
            receive(ParseResult.Parsed(uplink(receptionTime = clock.now())))
            val files = report()
            assertEquals(listOf("report.txt", "events.log"), files.map { it.name })
            for (file in files) assertFalse("51.98" in file.text || "5.123" in file.text, file.text)
        }

    @Test
    fun tellsWhatADeveloperNeeds(): TestResult =
        onMapper {
            mapWithSecrets()
            receive(ParseResult.Parsed(uplink(receptionTime = clock.now())))
            val (report, events) = report().map { it.text }
            val parts =
                listOf(
                    "Version: 1.2.3, of 2",
                    "Platform: linux, Debian 12",
                    "Installation id: id-1",
                    "TTS_V3 at host:8883, TLS on",
                    "nodes [node-1]",
                    "log.level = DEBUG",
                    "Session: runs",
                    "Position: Fix from",
                    "accuracy 4.0 m",
                    "Link: Connected",
                    "Upload to TTNMAPPER",
                    "Messages: 1, of other nodes 0",
                    "1 measurements",
                )
            for (part in parts) assertContains(report, part)
            assertFalse("Van" in report, "the name of a profile may be that of a person")
            // Every line of the events begins with its time in UTC
            val lines = events.trim().lines()
            assertEquals(emptyList(), lines.filterNot { Regex("""^\d{4}-\d\d-\d\dT[\d:.]+Z \w+ .+""").matches(it) })
        }
}
