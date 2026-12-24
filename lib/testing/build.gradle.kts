// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.library")
}

// Contract suites, one per port (ADR-0009 D5). They are ordinary code here and run in the
// test source sets of the modules that implement the port; no application depends on this module.
val fixtures =
    tasks.register<GenerateFixtures>("generateFixtures") {
        description = "Writes the object Fixtures from the test messages and the uploads that belong to them."
        folders.from("fixtures/tts", "fixtures/chirpstack", "upstream-fixtures")
        folders.from("golden/golden-ingress", "golden/golden-ingress-chirpstack")
        folders.from("golden/golden-uplink", "golden/golden-ttnmapper-v3")
        output = layout.buildDirectory.dir("generated/fixtures")
    }

kotlin {
    sourceSets {
        commonMain {
            kotlin.srcDir(fixtures)
            dependencies {
                api(project(":core"))
                api(kotlin("test"))
                api(libs.coroutines.test)
            }
        }
        jvmMain.dependencies { api(kotlin("test-junit")) }
        matching { it.name == "androidMain" }.configureEach {
            dependencies { api(kotlin("test-junit")) }
        }
    }
}
