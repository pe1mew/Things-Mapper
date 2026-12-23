// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-IN-05, for every adapter. */
class JsonFieldsTest {
    private fun fields(json: String) = JsonFields(Json.parseToJsonElement(json).jsonObject)

    @Test
    fun numbersMayStandInStrings() {
        val json = fields("""{"a":12,"b":"12","c":"-7.5","d":9007199254740993,"e":"true"}""")
        assertEquals(12, json.int("a"))
        assertEquals(12, json.long("b"))
        assertEquals(-7.5, json.double("c"))
        assertEquals(9_007_199_254_740_993, json.long("d"))
        assertTrue(json.isTrue("e"))
        assertEquals(emptyList(), json.malformed)
    }

    @Test
    fun whatIsAbsentIsNoProblem() {
        val json = fields("""{"a":null,"b":""}""")
        assertNull(json.int("a"))
        assertNull(json.time("b"))
        assertNull(json.text("b"))
        assertFalse("a" in json)
        assertFalse(json.isTrue("c"))
        assertNull(json.child("c").child("d").text("e"))
        assertEquals(emptyList(), json.children("c"))
        assertEquals(emptyList(), json.malformed)
    }

    @Test
    fun namesWhatItCannotRead() {
        val json = fields("""{"a":"x","b":{"c":[1,{"d":"NaN"}]},"e":[],"f":5,"g":{}}""")
        assertNull(json.int("a"))
        json.child("b").children("c").forEach { assertNull(it.double("d")) }
        assertNull(json.child("e").text("x"))
        assertEquals("5", json.text("f"))
        assertNull(json.text("g"))
        assertEquals(emptyList(), json.children("g"))
        assertEquals(listOf("a", "b.c[0]", "b.c[1].d", "e", "g", "g"), json.malformed)
    }

    @Test
    fun aLocationLeavesOutWhatIsZero() {
        val equator = fields("""{"location":{"longitude":32.6}}""").gatewayLocation()
        assertEquals(GatewayLocation(0.0, 32.6), equator)
        assertNull(fields("""{"location":{}}""").gatewayLocation())
        assertNull(fields("""{"location":{"latitude":"north","longitude":5}}""").gatewayLocation())
    }
}
