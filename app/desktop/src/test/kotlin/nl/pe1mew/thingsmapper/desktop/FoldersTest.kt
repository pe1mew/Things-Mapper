// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class FoldersTest {
    private val home = Path.of("/home/me")

    @Test
    fun theUsualPlaces() {
        val folders = Folders({ null }, home)
        assertEquals(Path.of("/home/me/.config/thingsmapper/settings.properties"), folders.settings)
        assertEquals(Path.of("/home/me/.config/thingsmapper/secrets.json"), folders.secrets)
        assertEquals(Path.of("/home/me/.local/share/thingsmapper"), folders.data)
        assertEquals(Path.of("/home/me/.cache/thingsmapper"), folders.cache)
        assertEquals(Path.of("/home/me/.local/state/thingsmapper/log"), folders.log)
        val files = listOf("/home/me/.config/thingsmapper/config.toml", "/etc/thingsmapper/config.toml")
        assertEquals(files.map(Path::of), folders.provisioning)
    }

    @Test
    fun otherPlacesByTheEnvironment() {
        val folders =
            Folders(mapOf("XDG_CONFIG_HOME" to "/c", "XDG_DATA_HOME" to "relative", "XDG_CACHE_HOME" to "")::get, home)
        assertEquals(Path.of("/c/thingsmapper"), folders.config)
        assertEquals(Path.of("/home/me/.local/share/thingsmapper"), folders.data)
        assertEquals(Path.of("/home/me/.cache/thingsmapper"), folders.cache)
    }
}
