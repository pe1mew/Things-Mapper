// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.interface")
}

// The rules for the sentences are common code; only a desktop or a Raspberry Pi has serial ports
kotlin {
    sourceSets {
        commonMain.dependencies { implementation(libs.coroutines.core) }
        commonTest.dependencies { implementation(libs.coroutines.test) }
        jvmMain.dependencies { implementation(libs.jserialcomm) }
    }
}
