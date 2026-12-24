// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    id("thingsmapper.library")
}

kotlin {
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    // On a phone: Android checks certificates with code of its own (TC-IN-13)
    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        withDeviceTestBuilder { sourceSetTreeName = "test" }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        packaging {
            resources.excludes += listOf("META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties")
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.ktor.client.core)
        }
        // MQTT: one library for the JVM and Android (ADR-0006); iOS follows with WP-4.1
        val jvmAndAndroidMain by creating {
            dependsOn(commonMain.get())
            dependencies { implementation(libs.hivemq.mqtt) }
        }
        jvmMain {
            dependsOn(jvmAndAndroidMain)
            dependencies { implementation(libs.ktor.client.okhttp) }
        }
        matching { it.name == "androidMain" }.configureEach {
            dependsOn(jvmAndAndroidMain)
            dependencies { implementation(libs.ktor.client.okhttp) }
        }
        iosMain.dependencies { implementation(libs.ktor.client.darwin) }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(libs.coroutines.test)
        }
        // The tests with a broker run on the JVM and on a phone
        jvmTest {
            kotlin.srcDir("src/brokerTest/kotlin")
            dependencies {
                implementation(project(":format-tts"))
                implementation(libs.okhttp.tls)
            }
        }
        matching { it.name == "androidDeviceTest" }.configureEach {
            kotlin.srcDir("src/brokerTest/kotlin")
            dependencies {
                implementation(project(":format-tts"))
                implementation(libs.okhttp.tls)
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.test.runner)
            }
        }
    }
}
