// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OptionsTest {
    private fun parse(vararg args: String) = Options.parse(args.toList())

    @Test
    fun allOfThem() {
        assertEquals(Options(), parse())
        assertEquals(Options(Path.of("a b.toml"), isKiosk = true), parse("--kiosk", "--config", "a b.toml"))
        assertEquals(Options(Path.of("/x=y")), parse("--config=/x=y"))
        assertEquals(Options(showsVersion = true), parse("--version"))
    }

    @Test
    fun whatIsWrong() {
        for (args in listOf(listOf("--config"), listOf("--config="), listOf("--Kiosk"), listOf("file.toml"))) {
            assertFailsWith<IllegalArgumentException>("$args") { Options.parse(args) }
        }
    }
}
