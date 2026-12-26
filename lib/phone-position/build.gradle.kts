// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.library")
}

// What the sources of a phone have in common, whoever works out the position. Only Android has it; what needs nothing
// of Android is common code, which is tested on every target
kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.coroutines.core)
        }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(libs.coroutines.test)
        }
    }
}
