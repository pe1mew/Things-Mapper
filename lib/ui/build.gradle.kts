// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    id("thingsmapper.compose-library")
}

kotlin {
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        // Without this the texts are missing in the application
        androidResources.enable = true
        // On a phone: its bars, buttons and camera (TC-MA-20)
        withDeviceTestBuilder { sourceSetTreeName = "test" }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(project(":map"))
            api(libs.compose.ui)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            implementation(libs.datetime)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.navigation.compose)
            implementation(libs.navigationevent.compose)
        }
        // QR codes: a library on the JVM and Android, the system itself on iOS
        val jvmAndAndroidMain by creating {
            dependsOn(commonMain.get())
            dependencies { implementation(libs.zxing) }
        }
        jvmMain { dependsOn(jvmAndAndroidMain) }
        matching { it.name == "androidMain" }.configureEach { dependsOn(jvmAndAndroidMain) }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(libs.coroutines.test)
        }
        jvmTest.dependencies {
            // The real forms of the profiles
            implementation(project(":format-chirpstack"))
            implementation(project(":format-tts"))
            implementation(libs.compose.ui.test)
            implementation(libs.zxing)
            implementation(libs.pdfbox.get().toString()) { isTransitive = false }
        }
        matching { it.name == "androidDeviceTest" }.configureEach {
            dependencies {
                implementation(libs.activity.compose)
                implementation(libs.compose.ui.test)
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.test.runner)
            }
        }
    }
}

compose.resources {
    packageOfResClass = "nl.pe1mew.thingsmapper.ui.resources"
}
