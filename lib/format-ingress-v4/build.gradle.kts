// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.library")
}

kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies { api(project(":core")) }
        commonTest.dependencies {
            implementation(project(":testing"))
            // The uploads of the test messages of both
            implementation(project(":format-tts"))
            implementation(project(":format-chirpstack"))
        }
    }
}
