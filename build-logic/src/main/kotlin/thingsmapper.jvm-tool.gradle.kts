// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for a command-line tool for developers on the JVM (TDS-9.4); not for an application.

plugins {
    application
    id("org.jetbrains.kotlin.jvm")
    id("thingsmapper.lint")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

group = "nl.pe1mew.thingsmapper"

kotlin {
    jvmToolchain(libs.findVersion("jdk").get().requiredVersion.toInt())
    compilerOptions.allWarningsAsErrors = true
}
