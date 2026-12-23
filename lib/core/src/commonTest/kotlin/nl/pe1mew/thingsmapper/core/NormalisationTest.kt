// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** TC-RU-07. */
class NormalisationTest {
    @Test
    fun codingRate() {
        val expected = mapOf("CR_4_5" to "4/5", "4/5" to "4/5", "4/5LI" to "4/5LI", "CR_LI_4_5" to "CR_LI_4_5")
        expected.forEach { (delivered, normal) -> assertEquals(normal, CodingRate.normalise(delivered)) }
    }

    @Test
    fun frequencyAsText() {
        assertEquals(Hz(868_100_000), Hz.parse("868100000"))
        assertNull(Hz.parse("868.1 MHz"))
    }

    @Test
    fun eui() {
        assertEquals("B827EBFFFE123456", Eui.parse("b827ebfffe123456").toString())
        assertNull(Eui.parse("b827ebfffe12345"))
        assertEquals(Eui.parse("B827EBFFFE123456"), Eui.fromGatewayId("eui-b827ebfffe123456"))
        assertNull(Eui.fromGatewayId("eui-attic"))
        assertNull(Eui.fromGatewayId("b827ebfffe123456"))
    }

    @Test
    fun netId() {
        assertEquals("000013", NetId.format("13"))
        assertEquals("C0002F", NetId.format("c0002f"))
        assertNull(NetId.format(""))
        assertNull(NetId.format("0000013"))
    }
}
