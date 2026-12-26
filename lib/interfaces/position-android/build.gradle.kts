// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.interface")
}

// Only Android has the receiver
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":phone-position"))
            implementation(libs.coroutines.core)
        }
    }
}
