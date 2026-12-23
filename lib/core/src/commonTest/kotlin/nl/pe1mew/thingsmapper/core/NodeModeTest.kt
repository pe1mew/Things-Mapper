// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The choice of the mode in FDS-4.6. */
class NodeModeTest {
    private val found = NodePosition.Found(52.0, 6.0)
    private val notDecoded = NodePosition.Missing(NoPositionReason.NOT_DECODED)
    private val noFields = NodePosition.Missing(NoPositionReason.NO_FIELDS)
    private val noFix = NodePosition.Missing(NoPositionReason.NO_FIX)

    private val app = NodeMode(PositionMode.APP, setByUser = false)
    private val node = NodeMode(PositionMode.NODE, setByUser = false)

    @Test
    fun theFirstDecodedPayloadDecides() {
        assertEquals(node, NodeMode.after(null, found))
        assertEquals(node, NodeMode.after(null, noFix))
        assertEquals(app, NodeMode.after(null, noFields))
        assertNull(NodeMode.after(null, notDecoded))
    }

    @Test
    fun aTrackerThatFindsItsFixLaterIsRecognised() {
        assertEquals(app, NodeMode.after(app, noFix))
        assertEquals(node, NodeMode.after(app, found))
    }

    @Test
    fun aTrackerThatLosesItsFixDoesNotJumpToThePhone() {
        listOf(noFix, noFields, notDecoded).forEach { assertEquals(node, NodeMode.after(node, it)) }
    }

    @Test
    fun theChoiceOfTheUserStays() {
        val byUser = NodeMode(PositionMode.APP, setByUser = true)
        assertEquals(byUser, NodeMode.after(byUser, found))
    }

    @Test
    fun withoutAModeTheAppPlacesTheNode() {
        assertEquals(PositionMode.APP, NodeMode.effective(null))
        assertEquals(PositionMode.NODE, NodeMode.effective(node))
    }
}
