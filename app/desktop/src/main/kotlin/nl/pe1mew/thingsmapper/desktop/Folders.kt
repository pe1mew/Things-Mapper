// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.div

/** Where the app keeps its files on Linux, by the XDG Base Directory Specification (TDS-9.3). */
internal class Folders(
    private val environment: (String) -> String? = System::getenv,
    private val home: Path = Path(System.getProperty("user.home")),
) {
    val config: Path = folder("XDG_CONFIG_HOME", ".config")
    val data: Path = folder("XDG_DATA_HOME", ".local/share")
    val cache: Path = folder("XDG_CACHE_HOME", ".cache")
    val state: Path = folder("XDG_STATE_HOME", ".local/state")

    val settings: Path = config / "settings.properties"
    val secrets: Path = config / "secrets.json"
    val log: Path = state / "log"
    val database: Path = data / "thingsmapper.db"

    /** The tiles of the map; whoever deletes them loses nothing. */
    val tiles: Path = cache / "tiles"
    val installation: Path = data / "installation.json"

    /** Held by the one copy of the app that runs. */
    val lock: Path = data / "lock"

    /** The places of the provisioning file; the first that exists is read. */
    val provisioning: List<Path> = listOf(config / "config.toml", Path("/etc/$NAME/config.toml"))

    private fun folder(
        variable: String,
        default: String,
    ): Path {
        // The specification says that a path that is not absolute is to be ignored
        val base = environment(variable)?.let(::Path)?.takeIf { it.isAbsolute } ?: (home / default)
        return base / NAME
    }

    private companion object {
        const val NAME = "thingsmapper"
    }
}
