// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** The user's own map (FDS-8.2, REQ-F-061, REQ-F-069). */
class OwnMapTest {
    private val stored = mutableMapOf<String, String>()
    private val settings = MemorySettings(stored)
    private val secrets = MemorySecrets()
    private val store = OwnMapStore(settings, secrets)

    private fun own(address: String = "https://{s}.maps.example/{z}/{x}/{y}.png?key=s3cret") =
        OwnMap(Secret(address), "© Example", 2..17, listOf("a", "b"))

    private fun problems(address: String) = own(address).problems()

    @Test
    fun whatIsRightHasNoProblems() {
        for (address in listOf(
            "https://{s}.maps.example/{z}/{x}/{y}.png?key=s3cret",
            "https://maps.example:8443/tiles/{z}/{y}/{x}",
            "https://[2001:db8::1]/{z}/{x}/{y}",
        )) {
            assertEquals(emptySet(), problems(address), address)
        }
    }

    @Test
    fun saysWhatIsWrong() {
        val noAddress = listOf("", "maps.example/{z}/{x}/{y}", "ftp://a/{z}/{x}/{y}", "https://a b/{z}/{x}/{y}")
        val noServer = listOf("https:///{z}/{x}/{y}", "https://me:pw@a/{z}/{x}/{y}", "https://a:port/{z}/{x}/{y}")
        for (address in noAddress + noServer) {
            assertEquals(setOf(OwnMapProblem.ADDRESS), problems(address), address)
        }
        for (part in listOf("{z}", "{x}", "{y}")) {
            val address = "https://a.example/{z}/{x}/{y}".replace(part, "1")
            assertEquals(setOf(OwnMapProblem.PLACES), problems(address), address)
        }
        assertEquals(setOf(OwnMapProblem.NOT_ENCRYPTED), problems("http://a.example/{z}/{x}/{y}"))
        assertEquals(emptySet(), own("http://a.example/{z}/{x}/{y}").copy(acceptsHttp = true).problems())
        for (names in listOf(emptyList(), listOf("a", "b c"), listOf("a/b"))) {
            assertEquals(setOf(OwnMapProblem.SUBDOMAINS), own().copy(subdomains = names).problems(), "$names")
        }
        assertEquals(setOf(OwnMapProblem.ATTRIBUTION), own().copy(attribution = "  ").problems())
        for (zooms in listOf(IntRange(5, 4), -1..10, 0..20)) {
            assertEquals(setOf(OwnMapProblem.ZOOMS), own().copy(zooms = zooms).problems(), "$zooms")
        }
    }

    @Test
    fun theMapGetsItsTilesThere() {
        val source = own().source()
        assertEquals("https://b.maps.example/3/2/1.png?key=s3cret", source.url(TileId(3, 2, 1)))
        assertEquals("© Example" to 2..17, source.attribution.text to source.zooms)
    }

    @Test
    fun comesBackAsItWas(): TestResult =
        runTest {
            assertNull(store.current.first())
            val plain = own("http://a.example/{z}/{x}/{y}").copy(subdomains = emptyList(), acceptsHttp = true)
            for (map in listOf(own(), plain)) {
                store.save(map)
                assertEquals(map, OwnMapStore(MemorySettings(stored), secrets).current.first())
            }
        }

    /** Another key alone changes the setting too, or the map would go on with the old one. */
    @Test
    fun anotherAddressIsNoticed(): TestResult =
        runTest {
            store.save(own())
            val before = settings.observe(MapSettings.own).value
            store.save(own("https://{s}.maps.example/{z}/{x}/{y}.png?key=0ther"))
            assertFalse(before == settings.observe(MapSettings.own).value)
        }

    /** REQ-F-170: the key of the provider stands with the secrets only. */
    @Test
    fun theAddressIsASecret(): TestResult =
        runTest {
            store.save(own())
            assertFalse("s3cret" in "$stored ${store.current.first()}")
            assertFalse("maps.example" in "$stored")
        }

    @Test
    fun aDamagedSettingIsNoMap(): TestResult =
        runTest {
            store.save(own())
            val good = settings.observe(MapSettings.own).value
            for (text in listOf(
                "x",
                good.replace("2-17", "2"),
                good.replace("2-17", "9-4"),
                good.replace("© Example", ""),
            )) {
                settings.set(MapSettings.own, text)
                assertNull(store.current.first(), text)
            }
        }

    @Test
    fun oneWithProblemsIsNotStored(): TestResult =
        runTest {
            assertFailsWith<IllegalArgumentException> { store.save(own("http://a.example/{z}/{x}/{y}")) }
            assertEquals(emptyMap(), stored)
            assertEquals(emptySet(), secrets.names)
        }
}
