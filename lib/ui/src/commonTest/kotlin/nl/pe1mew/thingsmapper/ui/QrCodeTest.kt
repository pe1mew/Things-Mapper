// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** On every platform, because each has its own maker of the code. */
class QrCodeTest {
    /** The three large squares by which a scanner finds the code; in the fourth corner there is none. */
    private fun QrCode.hasFinder(
        left: Int,
        top: Int,
    ): Boolean =
        (0..<FINDER).all { y ->
            (0..<FINDER).all { x ->
                val ring = maxOf(maxOf(3 - x, x - 3), maxOf(3 - y, y - 3))
                this[left + x, top + y] == (ring != 2)
            }
        }

    /**
     * Core Image draws nothing in the bare process of an iOS test, only on a simulator that is started or an iPhone
     * (memory/gotcha-log.md). Elsewhere `ProfileTransferTest` scans the code from the screen.
     */
    private val canDraw = qrCode("a") != null

    @Test
    fun theCodeStandsUpright() {
        if (!canDraw) return
        for (length in listOf(20, 500, 1500, 2900)) {
            val code = assertNotNull(qrCode("a".repeat(length)), "$length")
            val far = code.size - FINDER
            assertEquals(1, code.size % 4)
            val corners = listOf(0 to 0, far to 0, 0 to far, far to far).map { (x, y) -> code.hasFinder(x, y) }
            assertEquals(listOf(true, true, true, false), corners, "$length")
        }
    }

    @Test
    fun aLongerTextTakesMoreSquares() {
        if (!canDraw) return
        val sizes = listOf(20, 500, 1500, 2900).map { assertNotNull(qrCode("a".repeat(it))).size }
        assertEquals(sizes.sorted().distinct(), sizes)
        assertTrue(sizes.last() <= 177)
    }

    @Test
    fun tooMuchIsNoCode() = assertNull(qrCode("a".repeat(3000)))

    private companion object {
        const val FINDER = 7
    }
}
