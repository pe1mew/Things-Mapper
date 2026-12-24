// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.compose-library")
}

// Draws the approved pictures of the map again: -Pgolden=update
tasks.withType<Test>().configureEach {
    systemProperty("golden", providers.gradleProperty("golden").getOrElse("compare"))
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
        implementation(libs.okio)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.coroutines.test)
        implementation(libs.okio.fakefilesystem)
    }
}
