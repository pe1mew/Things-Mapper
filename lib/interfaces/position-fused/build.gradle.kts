// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    id("thingsmapper.interface")
}

// The only module with a library of Google, which is not free software: additional permission (a) of license.md
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":phone-position"))
            implementation(libs.coroutines.core)
        }
    }
    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        compilations.named("main") { defaultSourceSet.dependencies { implementation(libs.play.services.location) } }
    }
}
