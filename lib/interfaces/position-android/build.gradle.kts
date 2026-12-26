// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.interface")
}

// Only Android has the receiver; the rule for the height is common code, which is tested on every target
kotlin {
    sourceSets {
        commonMain.dependencies { implementation(libs.coroutines.core) }
    }
}
