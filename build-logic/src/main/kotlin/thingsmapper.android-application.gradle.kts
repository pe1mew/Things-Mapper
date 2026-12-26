// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for applications on Android with Compose: the shell and the map trial.

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("thingsmapper.lint")
    id("thingsmapper.module-graph")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun catalogueVersion(name: String): String = libs.findVersion(name).get().requiredVersion

group = "nl.pe1mew.thingsmapper"

android {
    compileSdk { release(catalogueVersion("android-compileSdk")) }
    defaultConfig {
        minSdk = catalogueVersion("android-minSdk").toInt()
        targetSdk = catalogueVersion("android-targetSdk").toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(catalogueVersion("jdk").toInt())
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}
