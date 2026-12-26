// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Measures the map renderer on a phone (WP-2.4, TC-P-03). A tool for developers, not an application of
// Things Mapper (REQ-C-015); the desktop trial (app/desktop, source set mapTrial) shares src/common.

plugins {
    id("thingsmapper.android-application")
}

android {
    namespace = "nl.pe1mew.thingsmapper.maptrial"
    defaultConfig {
        applicationId = "nl.pe1mew.thingsmapper.maptrial"
        versionCode = 1
        versionName = version.toString()
    }
    sourceSets.named("main") { kotlin.directories += "src/common/kotlin" }
    buildTypes.named("release") {
        // Android runs a debug build much slower. The key is the one of this computer: never publish this app
        signingConfig = signingConfigs.getByName("debug")
    }
    // Every jar of Netty, which comes with the MQTT client of `net`, has files with these names
    packaging.resources.excludes += listOf("META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties")
}

dependencies {
    implementation("nl.pe1mew.thingsmapper:map")
    implementation("nl.pe1mew.thingsmapper:net")
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
}
