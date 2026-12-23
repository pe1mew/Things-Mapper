// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Code style and static analysis, the same for libraries and shells (REQ-NF-042).

plugins {
    id("org.jlleitschuh.gradle.ktlint")
    id("io.gitlab.arturbosch.detekt")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

ktlint {
    version = libs.findVersion("ktlint").get().requiredVersion
    // Generated sources lie in build/
    filter { exclude { "/build/" in it.file.invariantSeparatorsPath } }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootDir.resolve("../build-logic/detekt.yml"))
    source.setFrom(files("src"))
}
