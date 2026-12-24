// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.interface")
}

kotlin {
    sourceSets.commonMain.dependencies { implementation(project(":format-ingress-v4")) }
    sourceSets.commonTest.dependencies { implementation(project(":format-tts")) }
}
