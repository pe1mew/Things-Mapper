// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("thingsmapper.database-library")
}

// What SQLDelight generates from the .sq files: no shell uses it, and nobody writes it
val generated = "nl.pe1mew.thingsmapper.data.db.**"

kotlin {
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    // On a phone or an emulator: Android has a SQLite of its own, and an old one (TDS-5.1)
    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        withDeviceTestBuilder { sourceSetTreeName = "test" }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation {
        filters { exclude { byNames.add(generated) } }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.sqldelight.runtime)
            implementation(libs.okio)
        }
        // The log is one of Java, which both have
        val jvmAndAndroidMain by creating { dependsOn(commonMain.get()) }
        jvmMain {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(libs.sqldelight.jvm)
                implementation(libs.sqlite.jdbc)
            }
        }
        matching { it.name == "androidMain" }.configureEach {
            dependsOn(jvmAndAndroidMain)
            dependencies {
                implementation(libs.androidx.sqlite.framework)
                implementation(libs.sqldelight.android)
            }
        }
        iosMain.dependencies { implementation(libs.sqldelight.native) }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(libs.coroutines.test)
        }
        // A session with real messages on a real database
        jvmTest.dependencies {
            implementation(project(":format-chirpstack"))
            implementation(project(":format-ingress-v4"))
            implementation(project(":format-tts"))
            implementation(project(":net"))
        }
        matching { it.name == "androidDeviceTest" }.configureEach {
            dependencies {
                implementation(libs.androidx.test.core)
                implementation(libs.androidx.test.runner)
            }
        }
    }
}

sqldelight {
    databases {
        create("ThingsMapperDb") {
            packageName = "nl.pe1mew.thingsmapper.data.db"
            dialect(libs.sqldelight.dialect)
            // A release adds its schema there (lib/README.md); from then on a change needs a migration
            val released = file("src/commonMain/sqldelight/databases")
            schemaOutputDirectory = released
            verifyMigrations = released.exists()
        }
    }
}

kover {
    reports { filters { excludes { classes(generated) } } }
}

// TC-ST-12 in full: -Pload=10x300, messages in a second x seconds (x pause between two exports in ms)
tasks.withType<Test>().configureEach {
    providers.gradleProperty("load").orNull?.split("x")?.let { load ->
        listOf("load.rate", "load.seconds", "load.pause").zip(load).forEach { (name, value) ->
            systemProperty(name, value)
        }
        testLogging.showStandardStreams = true
    }
}
