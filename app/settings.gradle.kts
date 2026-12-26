// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

pluginManagement {
    includeBuild("../build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "things-mapper-app"

// The shells build against the current library source (ADR-0009 D1)
includeBuild("../lib")

include(":desktop")
include(":ios-kit")

// Only where an Android SDK is configured, as in lib/
val hasAndroidSdk =
    listOf("ANDROID_HOME", "ANDROID_SDK_ROOT").any { !providers.environmentVariable(it).orNull.isNullOrBlank() } ||
        file("local.properties").let { it.isFile && "sdk.dir=" in it.readText() }
if (hasAndroidSdk) {
    include(":android")
    // A tool for developers, built and checked here
    include(":map-trial")
    project(":map-trial").projectDir = file("../tools/map-trial")
}
