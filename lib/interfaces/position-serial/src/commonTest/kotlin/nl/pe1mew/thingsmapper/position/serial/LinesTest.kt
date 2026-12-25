// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import kotlin.test.Test
import kotlin.test.assertEquals

class LinesTest {
    private fun Lines.add(text: String) = text.map { it.code.toByte() }.toByteArray().let { add(it, it.size) }

    @Test
    fun sentencesInPieces() {
        val lines = Lines()
        assertEquals(emptyList(), lines.add("9,N*1F\r\n\$GPG"))
        assertEquals(emptyList(), lines.add("GA,1*00"))
        assertEquals(listOf("\$GPGGA,1*00"), lines.add("\r\n"))
        assertEquals(listOf("\$A*00", "\$B*00"), lines.add("\$A*00\n\n\$B*00\r\n\$C"))
    }

    @Test
    fun aLostEndOfTheLine() {
        assertEquals(listOf("\$GPGGA,14", "\$B*00"), Lines().add("\$GPGGA,14\$B*00\n"))
    }

    /** Another device, or a wrong speed: no line may grow without end. */
    @Test
    fun noiseStaysShort() {
        val lines = Lines()
        assertEquals(emptyList(), lines.add("\u00ff\u0000noise"))
        assertEquals(emptyList(), lines.add("$" + "x".repeat(5000)))
        assertEquals(listOf("$" + "x".repeat(120)), lines.add("\n"))
    }

    @Test
    fun onlyWhatWasRead() {
        val bytes = "\$A*00\n\$B*00\n".encodeToByteArray()
        assertEquals(listOf("\$A*00"), Lines().add(bytes, 6))
    }
}
