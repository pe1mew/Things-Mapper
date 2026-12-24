// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for every library in lib/ (ADR-0009 D4, D5; TDS §3, §11):
// the four targets, common tests on each of them, lint, ABI dump, coverage.

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlinx.kover")
    id("thingsmapper.lint")
    id("thingsmapper.module-graph")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun catalogueVersion(name: String): String = libs.findVersion(name).get().requiredVersion

group = "nl.pe1mew.thingsmapper"

// The Android target exists only where an Android SDK is configured, so the
// libraries also build on a Linux host without one (ADR-0009 D4).
val hasAndroidSdk =
    listOf("ANDROID_HOME", "ANDROID_SDK_ROOT").any { !providers.environmentVariable(it).orNull.isNullOrBlank() } ||
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .orNull
            ?.lineSequence()
            ?.any { it.startsWith("sdk.dir=") } == true

if (hasAndroidSdk) {
    pluginManager.apply("com.android.kotlin.multiplatform.library")
} else {
    logger.warn("No Android SDK configured: the Android target and the ABI check of $path are skipped.")
    // The ABI dump covers all targets. Without Android it has another layout,
    // so it can be neither compared nor updated here; CI compares it.
    tasks.matching { it.name == "checkKotlinAbi" || it.name == "updateKotlinAbi" }.configureEach { enabled = false }
}

kotlin {
    jvmToolchain(catalogueVersion("jdk").toInt())

    jvm()
    iosArm64()
    iosSimulatorArm64()

    targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
        namespace = "nl.pe1mew.thingsmapper.${project.name.replace('-', '.')}"
        compileSdk { release(catalogueVersion("android-compileSdk")) }
        minSdk = catalogueVersion("android-minSdk").toInt()
        withHostTest {}
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}

// The log of CI is then enough to see why a test failed
tasks.withType<AbstractTestTask>().configureEach {
    testLogging.exceptionFormat = TestExceptionFormat.FULL
}
