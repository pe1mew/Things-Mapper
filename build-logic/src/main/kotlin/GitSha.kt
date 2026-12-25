// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import java.time.OffsetDateTime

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

/**
 * When that commit was made, in seconds since 1970, or empty when neither CI nor git tells. Not the time of the build:
 * the same commit gives the same package.
 */
fun ProviderFactory.commitTime(): Provider<String> =
    environmentVariable("COMMIT_TIME")
        .filter { it.isNotBlank() }
        .map { OffsetDateTime.parse(it).toEpochSecond().toString() }
        .orElse(
            exec {
                commandLine("git", "log", "-1", "--format=%ct")
                isIgnoreExitValue = true
            }.standardOutput.asText
                .map { it.trim() },
        )
