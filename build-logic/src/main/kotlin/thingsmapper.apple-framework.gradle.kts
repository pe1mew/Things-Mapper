// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for the Kotlin side of the iOS shell (TDS-9.7): the iOS targets only.

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("thingsmapper.lint")
    id("thingsmapper.shell")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

group = "nl.pe1mew.thingsmapper"

kotlin {
    jvmToolchain(libs.findVersion("jdk").get().requiredVersion.toInt())
    iosArm64()
    iosSimulatorArm64()
    compilerOptions.allWarningsAsErrors = true
}
