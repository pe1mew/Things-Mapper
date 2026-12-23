// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for applications on the JVM with Compose: the desktop shell (TDS-3.7).

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("thingsmapper.lint")
    id("thingsmapper.shell")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

group = "nl.pe1mew.thingsmapper"

kotlin {
    jvmToolchain(libs.findVersion("jdk").get().requiredVersion.toInt())
    compilerOptions.allWarningsAsErrors = true
}
