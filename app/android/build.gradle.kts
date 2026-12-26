// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuildConfigField

plugins {
    id("thingsmapper.android-application")
    id("thingsmapper.shell")
}

thingsmapper {
    interfaces("node-unconnected", "position-android", "source-chirpstack-mqtt", "source-tts-mqtt")
    interfaces("target-custom-v3", "target-custom-v4", "target-ttnmapper-chirpstack", "target-ttnmapper-tts")
    // The only one with a library that is not free software (REQ-C-003)
    interfacesOf("play", "position-fused")
}

android {
    namespace = "nl.pe1mew.thingsmapper.android"
    defaultConfig {
        applicationId = "nl.pe1mew.thingsmapper"
        versionCode = 1
        versionName = version.toString()
    }
    buildFeatures.buildConfig = true
    // With Google Play services or without: the same app for Android, so that one takes the place of the other (TDS-9.5)
    flavorDimensions += "services"
    productFlavors {
        create("foss") { isDefault = true }
        create("play")
    }
    buildTypes {
        named("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "rules.pro")
        }
        // Beside an app from a store, with an installation id and data of its own
        named("debug") { applicationIdSuffix = ".debug" }
        // The release as it is, to try on a phone. The key is the one of this computer: never publish this app
        create("trial") {
            initWith(getByName("release"))
            applicationIdSuffix = ".trial"
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // Every jar of Netty, which comes with the MQTT client of `net`, has files with these names
    packaging.resources.excludes += listOf("META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties")
    sourceSets.named("test") { kotlin.directories += "../common/test/kotlin" }
}

// The icons, drawn from the master by the desktop project (04 GUI design, section 2.5)
val icons = configurations.dependencyScope("icons")
val iconFiles = configurations.resolvable("iconFiles") { extendsFrom(icons.get()) }
val gitSha = providers.gitSha()
val commitTime = providers.commitTime()

// What is in the package, what the user is asked and what Android may do with the app: the tests of `foss` and of `play`
// look at the libraries and the manifest of the release of each
androidComponents.onVariants(androidComponents.selector().withBuildType("release")) { variant ->
    val manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
    val tests = "test${variant.flavorName.orEmpty().replaceFirstChar(Char::uppercase)}DebugUnitTest"
    tasks.withType<Test>().named { it == tests }.configureEach {
        knowsShippedGroups(configurations.named("${variant.name}RuntimeClasspath"))
        inputs.file(manifest).withPathSensitivity(PathSensitivity.NONE)
        jvmArgumentProviders.add { listOf("-DmergedManifest=${manifest.get().asFile}") }
    }
}

androidComponents.onVariants { variant ->
    val task =
        tasks.register<CopyResources>("copy${variant.name.replaceFirstChar(Char::uppercase)}Icons") {
            from.from(iconFiles)
        }
    variant.sources.res?.addGeneratedSourceDirectory(task, CopyResources::output)
    variant.buildConfigFields?.apply {
        put("GIT_SHA", gitSha.map { BuildConfigField("String", "\"$it\"", "The commit") })
        put("BUILT_AT", commitTime.map { BuildConfigField("long", "${it.ifEmpty { "0" }}L", "Of the commit, in s") })
    }
}

dependencies {
    implementation("nl.pe1mew.thingsmapper:core")
    implementation("nl.pe1mew.thingsmapper:data")
    implementation("nl.pe1mew.thingsmapper:net")
    implementation("nl.pe1mew.thingsmapper:ui")
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.zxing.android)
    "icons"(project(":desktop", "androidIcons"))
    testImplementation(kotlin("test-junit"))
}
