// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.util.Properties

/** Version and commit of this build, written into the resources by Gradle. */
internal object BuildInfo {
    private val properties =
        Properties().apply {
            checkNotNull(BuildInfo::class.java.getResourceAsStream("/build.properties")).use(::load)
        }

    val version: String = properties.getProperty("version")
    val gitSha: String = properties.getProperty("gitSha")

    override fun toString(): String = "Things Mapper $version ($gitSha)"
}
