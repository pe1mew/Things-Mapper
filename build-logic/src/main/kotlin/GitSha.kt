// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

private const val SHA_LENGTH = 12

/**
 * The commit of this build, shown with the version. CI names the commit itself,
 * because its container has no git history.
 */
fun ProviderFactory.gitSha(): Provider<String> =
    environmentVariable("GITHUB_SHA").map { it.take(SHA_LENGTH) }.orElse(
        exec {
            commandLine("git", "describe", "--always", "--dirty", "--abbrev=$SHA_LENGTH", "--exclude=*")
            isIgnoreExitValue = true
        }.standardOutput.asText
            .map { it.trim().ifEmpty { "unknown" } },
    )
