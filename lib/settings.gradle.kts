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

rootProject.name = "things-mapper-lib"

include(":core")
include(":testing")

// One module per interface (ADR-0014 D1); a folder here is what makes it an interface module
listOf("node-unconnected").forEach {
    include(":$it")
    project(":$it").projectDir = file("interfaces/$it")
}
