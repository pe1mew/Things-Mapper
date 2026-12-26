// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.compose-library")
}

kotlin {
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    sourceSets.commonMain.dependencies {
        api(project(":core"))
        api(libs.compose.ui)
        implementation(libs.compose.foundation)
        implementation(libs.lifecycle.runtime.compose)
        implementation(libs.okio)
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":testing"))
        implementation(libs.coroutines.test)
        implementation(libs.okio.fakefilesystem)
    }
}
