// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-PO-15 with the cases of FIX-POS. */
class PayloadPositionTest {
    private fun find(json: String?) = PayloadPosition.find(json?.let(Json::parseToJsonElement))

    private fun assertFound(vararg payloads: String) =
        payloads.forEach { assertEquals(NodePosition.Found(52.5, 5.5), find(it), it) }

    private fun assertMissing(
        reason: NoPositionReason,
        vararg payloads: String?,
    ) = payloads.forEach { assertEquals(NodePosition.Missing(reason), find(it), it) }

    @Test
    fun knowsEveryName() {
        listOf("lat", "latitude", "latitudeDeg", "gps_lat").forEach { assertFound("""{"$it":52.5,"lon":5.5}""") }
        listOf("lon", "lng", "long", "longitude", "longitudeDeg", "gps_lng").forEach {
            assertFound("""{"lat":52.5,"$it":5.5}""")
        }
        val position = NodePosition.Found(52.5, 5.5, alt = 7.0, accuracyM = 3.0, hdop = 1.5, satellites = 9)
        val names =
            listOf("alt", "altitude", "height", "gpsalt", "gps_alt").map { listOf(it, "acc", "hdop", "sats") } +
                listOf("accuracy", "hacc").map { listOf("alt", it, "gps_hdop", "satellites") } +
                listOf("numsat", "numsats").map { listOf("alt", "acc", "hdop", it) }
        names.forEach {
            val payload = """{"lat":52.5,"lon":5.5,"${it[0]}":7,"${it[1]}":3,"${it[2]}":1.5,"${it[3]}":9}"""
            assertEquals(position, find(payload), payload)
        }
    }

    @Test
    fun readsNumbersInStringsAndAnyCase() {
        assertFound("""{"LAT":"52.5","Longitude":" 5.5 "}""", """{"lat":null,"latitude":52.5,"lon":5.5}""")
    }

    @Test
    fun looksInOtherPlaces() {
        assertFound(
            """{"location":{"lat":52.5,"lon":5.5}}""",
            """{"GPS":{"lat":52.5,"lon":5.5}}""",
            """{"value":{"lat":52.5,"lon":5.5}}""",
            """{"gps_1":{"latitude":52.5,"longitude":5.5}}""",
            """{"gpsLocation":{"1":{"latitude":52.5,"longitude":5.5}}}""",
        )
    }

    @Test
    fun takesTheFirstPlaceThatHasBoth() {
        assertFound(
            """{"location":{"lat":1.5,"lon":1.5},"lat":52.5,"lon":5.5}""",
            """{"lat":1.5,"gps":{"lat":52.5,"lon":5.5}}""",
            """{"value":{"lat":1.5,"lon":1.5},"location":{"lat":52.5,"lon":5.5}}""",
            """{"gps_10":{"lat":1.5,"lon":1.5},"gps_2":{"lat":52.5,"lon":5.5}}""",
            """{"gpsLocation":{"10":{"lat":1.5,"lon":1.5},"2":{"lat":52.5,"lon":5.5}}}""",
        )
        // Also when what stands there is not valid
        assertMissing(NoPositionReason.NO_FIX, """{"lat":0,"lon":0,"gps":{"lat":52.5,"lon":5.5}}""")
    }

    @Test
    fun takesTheRestFromThatPlaceOrElseFromTheTop() {
        assertEquals(
            NodePosition.Found(52.5, 5.5, alt = 7.0, hdop = 1.5),
            find("""{"alt":1,"hdop":1.5,"gps":{"lat":52.5,"lon":5.5,"alt":7}}"""),
        )
    }

    @Test
    fun saysWhyThereIsNone() {
        assertMissing(NoPositionReason.NOT_DECODED, null, "null")
        assertMissing(NoPositionReason.NO_FIELDS, "{}", """{"temperature":21}""", """{"lat":52.5}""", "[1]", "5")
        assertMissing(
            NoPositionReason.NO_FIX,
            """{"lat":0,"lon":0}""",
            """{"lat":null,"lon":null}""",
            """{"lat":"none","lon":5.5}""",
            """{"lat":true,"lon":5.5}""",
            """{"lat":91,"lon":5.5}""",
            """{"lat":52.5,"lon":181}""",
            """{"lat":24.35,"lon":24.35}""",
            """{"lat":-39.096433,"lon":-27.514306}""",
            """{"lat":52.5,"lon":5.5,"fixFailed":true}""",
            """{"gnss_fix":false,"gps":{"lat":52.5,"lon":5.5}}""",
            """{"gps":{"lat":52.5,"lon":5.5,"gnss_fix":"false"}}""",
        )
        assertFound("""{"lat":52.5,"lon":5.5,"fixFailed":false,"gnss_fix":true}""")
    }
}
