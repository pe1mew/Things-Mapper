// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.EpochNanos
import java.util.Properties

/** Version and commit of this build, written into the resources by Gradle. */
internal object BuildInfo {
    private val properties =
        Properties().apply {
            checkNotNull(BuildInfo::class.java.getResourceAsStream("/build.properties")).use(::load)
        }

    val version: String = properties.getProperty("version")
    val gitSha: String = properties.getProperty("gitSha")

    /** Of the commit; 1970 when the build did not know it. */
    val builtAt: EpochNanos = EpochNanos((properties.getProperty("builtAt").toLongOrNull() ?: 0) * NANOS)

    private const val NANOS = 1_000_000_000L

    override fun toString(): String = "Things Mapper $version ($gitSha)"
}
