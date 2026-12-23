// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TileSourceTest {
    private val own = Attribution("a server of my own")

    @Test
    fun theAddressOfATile() {
        assertEquals("https://tile.openstreetmap.org/3/5/2.png", TileSource.OPEN_STREET_MAP.url(TileId(3, 5, 2)))
        val source = TileSource("https://{s}.example.org/{x}/{y}/{z}", own, subdomains = listOf("a", "b"))
        assertEquals(
            listOf("https://a.example.org/0/0/1", "https://b.example.org/1/0/1"),
            listOf(source.url(TileId(1, 0, 0)), source.url(TileId(1, 1, 0))),
        )
    }

    @Test
    fun onlyHttpsUnlessTheUserAcceptsIt() {
        val address = "http://example.org/{z}/{x}/{y}.png"
        assertFailsWith<IllegalArgumentException> { TileSource(address, own) }
        assertFailsWith<IllegalArgumentException> { TileSource("file:///{z}/{x}/{y}", own, acceptsHttp = true) }
        TileSource(address, own, acceptsHttp = true)
    }

    @Test
    fun anAddressThatCannotWorkIsRefused() {
        assertFailsWith<IllegalArgumentException> { TileSource("https://example.org/{z}/{x}.png", own) }
        assertFailsWith<IllegalArgumentException> { TileSource("https://{s}.example.org/{z}/{x}/{y}", own) }
        assertFailsWith<IllegalArgumentException> {
            TileSource(
                "https://example.org/{z}/{x}/{y}",
                own,
                zooms = IntRange.EMPTY,
            )
        }
    }

    @Test
    fun theFolderDependsOnTheAddressOnly() {
        val address = "https://example.org/{z}/{x}/{y}"
        assertEquals(TileSource(address, Attribution("a")).id, TileSource(address, Attribution("b"), zooms = 3..9).id)
        assertNotEquals(TileSource(address, own).id, TileSource("$address.png", own).id)
        assertTrue(Regex("[0-9a-f]+").matches(TileSource(address, own).id))
    }
}
