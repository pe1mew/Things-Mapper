// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.SessionError
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.exampleTime
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** REQ-F-102 and TC-SO-03: the texts, their translation, and numbers with their units. */
class PhraseTest {
    private val folder = File("src/commonMain/composeResources")

    private fun texts(language: String): Map<String, String> {
        val file =
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
                File(folder, "$language/strings.xml"),
            )
        val entries = file.getElementsByTagName("string")
        return (0..<entries.length).map { entries.item(it) as Element }.associate {
            it.getAttribute("name") to it.textContent
        }
    }

    private fun placeholders(text: String) =
        Regex("""%\d\$\w""")
            .findAll(text)
            .map { it.value }
            .toList()
            .sorted()

    @Test
    fun everyLanguageHasEveryText() {
        val english = texts("values")
        assertTrue(english.size > 50)
        val others = checkNotNull(folder.list()).filter { it.startsWith("values-") }
        assertEquals(listOf("values-nl"), others)
        for (language in others) {
            val texts = texts(language)
            assertEquals(english.keys, texts.keys, language)
            for ((name, text) in english) {
                assertEquals(placeholders(text), placeholders(texts.getValue(name)), "$language, $name")
            }
        }
    }

    /** 04 GUI design, section 9: a node is never called a device. */
    @Test
    fun oneWordPerThing() {
        for (language in listOf("values", "values-nl")) {
            for ((name, text) in texts(language)) {
                assertTrue(!Regex("device|apparaat|sensor", RegexOption.IGNORE_CASE).containsMatchIn(text), name)
            }
        }
    }

    @Test
    fun timesAreShort() {
        val times =
            listOf(0.seconds, 59.9.seconds, 60.seconds, 42.minutes, 59.9.minutes, 68.minutes, 26.hours + 5.minutes)
        val shown = listOf("0 s", "59 s", "1 min", "42 min", "59 min", "1 h 08", "26 h 05")
        assertEquals(shown, times.map { time(it).shown })
        assertEquals("0 s", time((-3).seconds).shown)
        assertEquals("1 u 08", time(68.minutes).shownIn("nl"))
    }

    @Test
    fun distancesAreAsPreciseAsNeeded() {
        val shown = mapOf(4.25 to "4 m", 999.4 to "999 m", 999.6 to "1.0 km", 6270.0 to "6.3 km", 21_300.0 to "21 km")
        for ((metres, text) in shown) assertEquals(text, distance(metres).shown)
        assertEquals("9.9 km", distance(9940.0).shown)
        assertEquals("10 km", distance(9960.0).shown)
        assertEquals("6,3 km", distance(6270.0).shownIn("nl"))
    }

    @Test
    fun negativeNumbersHaveAMinusSign() {
        assertEquals("−97 dBm", dbm(-97.4).shown)
        assertEquals("−0.5", Phrase.Decimal(-5).shown)
        assertEquals("0 dBm", dbm(-0.4).shown)
    }

    /** What the user or a server has named is shown as it is. */
    @Test
    fun namesAreNotTouched() {
        assertEquals("100% %1\$s", joined(listOf(Phrase.Verbatim("100% %1\$s"))).shown)
        assertEquals("a%2\$s · b", joined(listOf(Phrase.Verbatim("a%2\$s"), Phrase.Verbatim("b"))).shown)
    }

    /** REQ-F-010. */
    @Test
    fun theSessionBarNamesEveryState() {
        val session = exampleSession()

        fun line(state: SessionState) = sessionLine(state, Tone.WARN, exampleTime(42 * 60))
        assertNull(line(SessionState.Idle()))
        assertEquals("Mapping · 42 min", line(SessionState.Running(session))?.text?.shown)
        assertEquals("Starting · 42 min", line(SessionState.Starting(session))?.text?.shown)
        assertEquals("Stopping · 42 min", line(SessionState.Stopping(session))?.text?.shown)
        assertEquals(Tone.WARN, line(SessionState.Running(session))?.tone)
        val refused = SessionError.Link(BindingId("b"), LinkError.NotAuthorised)
        val ended = line(SessionState.Error(session, refused))
        assertEquals("Mapping stopped" to Tone.ERROR, ended?.text?.shown to ended?.tone)
    }
}
