// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-IS-07, the order and the closing of banners (04 GUI design, SCR-13). */
class BannerQueueTest {
    private fun banner(
        kind: BannerKind,
        about: String = "",
    ) = Banner(BannerKey(kind, about), Phrase.Verbatim("$kind $about"))

    private val BannerQueue.kinds get() = shown.map { it.key.kind }

    @Test
    fun theMostImportantOneComesFirst() {
        val queue =
            BannerQueue().with(
                listOf(
                    banner(BannerKind.POINTS_HIDDEN),
                    banner(BannerKind.UPLOAD_PAUSED),
                    banner(BannerKind.NO_POSITION),
                    banner(BannerKind.SESSION_ENDED),
                    banner(BannerKind.LINK_DOWN),
                ),
            )
        val order =
            listOf(
                BannerKind.SESSION_ENDED,
                BannerKind.LINK_DOWN,
                BannerKind.NO_POSITION,
                BannerKind.UPLOAD_PAUSED,
                BannerKind.POINTS_HIDDEN,
            )
        assertEquals(order, queue.kinds)
    }

    @Test
    fun aClosedBannerComesBackTheNextTime() {
        val down = banner(BannerKind.LINK_DOWN)
        val closed = BannerQueue().with(listOf(down)).without(down.key)
        assertEquals(emptyList(), closed.kinds)
        assertEquals(emptyList(), closed.with(listOf(down)).kinds, "its cause is still there")
        assertEquals(listOf(BannerKind.LINK_DOWN), closed.with(emptyList()).with(listOf(down)).kinds)
    }

    @Test
    fun someStayAwayUntilTheNextSession() {
        val hint = banner(BannerKind.NODE_HINT, "tracker-7")
        val closed = BannerQueue().with(listOf(hint)).without(hint.key)
        val again = closed.with(emptyList()).with(listOf(hint))
        assertEquals(emptyList(), again.kinds)
        assertEquals(listOf(BannerKind.NODE_HINT), again.sessionStarted().kinds)
    }

    @Test
    fun aNewSessionDoesNotBringTheOthersBack() {
        val paused = banner(BannerKind.UPLOAD_PAUSED, "ttnmapper.org")
        val closed = BannerQueue().with(listOf(paused)).without(paused.key).sessionStarted()
        assertEquals(emptyList(), closed.kinds)
    }

    @Test
    fun closingOneLeavesAnotherOfItsKind() {
        val both = listOf(banner(BannerKind.UPLOAD_PAUSED, "ttnmapper.org"), banner(BannerKind.UPLOAD_PAUSED, "mine"))
        assertEquals(both.drop(1), BannerQueue().with(both).without(both.first().key).shown)
    }
}
