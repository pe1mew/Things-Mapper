// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The arrangement of the screens (REQ-P-006) and what the bar with the indicators says. */
class FrameTest {
    @Test
    fun theSizeOfTheWindowDecidesTheArrangement() {
        val sizes =
            mapOf(
                (360 to 640) to AppLayout.PHONE,
                (740 to 360) to AppLayout.PHONE,
                (915 to 412) to AppLayout.PHONE,
                (800 to 1280) to AppLayout.PHONE,
                (1024 to 600) to AppLayout.DESKTOP,
                (1280 to 800) to AppLayout.DESKTOP,
            )
        for ((size, layout) in sizes) {
            assertEquals(layout, AppLayout.of(size.first.dp, size.second.dp, isKiosk = false), "$size")
        }
        assertEquals(AppLayout.KIOSK, AppLayout.of(800.dp, 480.dp, isKiosk = true))
    }

    @Test
    fun theSessionBarIsThereWhereStopIsNot() {
        val session = SessionLine(Phrase.Verbatim(""), Tone.OK)
        for (screen in Screen.entries) {
            val bar = FrameState(AppLayout.PHONE, screen, session).bar
            if (screen in listOf(Screen.MAP, Screen.DRIVE)) assertNull(bar, "$screen") else assertEquals(session, bar)
        }
    }

    private fun need(
        kind: IndicatorKind,
        tone: Tone = Tone.OK,
        full: Dp = 120.dp,
    ) = Need(kind, tone, full, brief = 36.dp)

    private val four = IndicatorKind.entries.map { need(it) }

    @Test
    fun theBarSaysAsMuchAsFits() {
        assertEquals(List(4) { Shown.FULL }, shown(four, 480.dp))
        // The packet first, then the position; the link has no room any more
        val some = mapOf(IndicatorKind.PACKET to Shown.FULL, IndicatorKind.POSITION to Shown.FULL)
        assertEquals(four.map { some[it.kind] ?: Shown.BRIEF }, shown(four, 360.dp))
        assertEquals(List(4) { Shown.BRIEF }, shown(four, 144.dp))
    }

    /** What is short enough for the room that is left is said in full, after something longer was not. */
    @Test
    fun aLongTextDoesNotKeepTheOthersShort() {
        val needs = listOf(need(IndicatorKind.PACKET, full = 300.dp), need(IndicatorKind.POSITION, full = 60.dp))
        assertEquals(listOf(Shown.BRIEF, Shown.FULL), shown(needs, 100.dp))
    }

    @Test
    fun whatIsWrongKeepsItsWordsLongest() {
        val needs =
            listOf(
                need(IndicatorKind.LINK, Tone.WARN),
                need(IndicatorKind.POSITION),
                need(IndicatorKind.PACKET, Tone.NEUTRAL),
                need(IndicatorKind.UPLOAD, Tone.ERROR),
            )
        val (words, icon, mark) = Triple(Shown.BRIEF, Shown.ICON, Shown.MARK)
        assertEquals(listOf(words, icon, words, words), shown(needs, 143.dp))
        assertEquals(listOf(words, icon, icon, words), shown(needs, 72.dp))
        assertEquals(listOf(mark, icon, icon, words), shown(needs, 71.dp))
        assertEquals(listOf(mark, icon, icon, mark), shown(needs, 20.dp))
    }

    /** Or the bar would change with every digit of the age. */
    @Test
    fun oneDigitMoreChangesNothing() {
        fun shownWith(full: Dp) = shown(listOf(need(IndicatorKind.PACKET, full = full)), 125.dp)
        assertEquals(shownWith(121.dp), shownWith(131.dp))
    }
}
