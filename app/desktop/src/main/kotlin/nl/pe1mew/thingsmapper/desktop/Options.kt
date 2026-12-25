// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Path
import kotlin.io.path.Path

/** What the command line asks for; it wins over the provisioning file (FDS §3.7). */
internal data class Options(
    val config: Path? = null,
    val isKiosk: Boolean = false,
    val showsVersion: Boolean = false,
) {
    companion object {
        /** Throws an [IllegalArgumentException] with a text for the user when an argument is wrong. */
        fun parse(args: List<String>): Options {
            var options = Options()
            val rest = args.iterator()
            while (rest.hasNext()) {
                val arg = rest.next()
                options =
                    when {
                        arg == "--version" -> options.copy(showsVersion = true)
                        arg == "--kiosk" -> options.copy(isKiosk = true)
                        arg.startsWith("--config=") -> options.copy(config = path(arg.substringAfter('=')))
                        arg == "--config" -> options.copy(config = path(if (rest.hasNext()) rest.next() else ""))
                        else -> throw IllegalArgumentException("unknown argument $arg")
                    }
            }
            return options
        }

        private fun path(text: String): Path {
            require(text.isNotEmpty()) { "--config needs a file" }
            return Path(text)
        }
    }
}
