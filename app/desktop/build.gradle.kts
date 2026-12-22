// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("thingsmapper.jvm-application")
}

val jdk =
    libs.versions.jdk
        .get()
        .toInt()

// Draws the icons from the master drawing (04 GUI design, section 2.5)
val icon = sourceSets.create("icon")

dependencies {
    implementation("nl.pe1mew.thingsmapper:core")
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    testImplementation(kotlin("test"))
    "iconImplementation"(libs.compose.ui)
}

val iconMaster = rootDir.resolve("../design/gui/app-icon-master.svg")
val iconFolder = layout.buildDirectory.dir("generated/icon")
val drawIcon =
    tasks.register<JavaExec>("drawIcon") {
        description = "Draws the application icon as PNG from the master drawing."
        val master = iconMaster.path
        val output = iconFolder.map { it.file("thingsmapper.png") }
        inputs.file(master).withPathSensitivity(PathSensitivity.NONE)
        outputs.file(output)
        classpath = icon.runtimeClasspath
        mainClass = "DrawIconKt"
        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jdk) }
        systemProperty("java.awt.headless", "true")
        argumentProviders.add { listOf(master, output.get().asFile.path) }
    }

// Shown by --version. CI names the commit itself; its container has no git history.
val gitSha =
    providers.environmentVariable("GITHUB_SHA").map { it.take(12) }.orElse(
        providers
            .exec {
                commandLine("git", "describe", "--always", "--dirty", "--abbrev=12", "--exclude=*")
                isIgnoreExitValue = true
            }.standardOutput.asText
            .map { it.trim().ifEmpty { "unknown" } },
    )

tasks.processResources {
    val values = mapOf("version" to version.toString(), "gitSha" to gitSha.get())
    inputs.properties(values)
    filesMatching("build.properties") { expand(values) }
    from(drawIcon)
}

compose.desktop.application {
    mainClass = "nl.pe1mew.thingsmapper.desktop.MainKt"
    // jpackage and the bundled runtime come from the toolchain, not from the JDK that runs Gradle
    javaHome =
        javaToolchains
            .launcherFor { languageVersion = JavaLanguageVersion.of(jdk) }
            .get()
            .metadata.installationPath.asFile.path

    nativeDistributions {
        targetFormats(TargetFormat.Deb)
        packageName = "thingsmapper"
        packageVersion = version.toString().removeSuffix("-SNAPSHOT")
        description = "Maps LoRaWAN coverage from received uplinks and a position"
        vendor = "Things Mapper"
        licenseFile = rootDir.resolve("../LICENSE")
        // No target: only to try the bundled runtime on a Mac, where a version may not start with 0
        macOS { packageVersion = "1.0.0" }
        linux {
            // The menu entry is a file of the package (packaging/), not made by a script after installing
            debMaintainer = "pe1mew@users.noreply.github.com"
            appCategory = "utils"
            iconFile = iconFolder.map { it.file("thingsmapper.png") }
        }
    }
}

// jpackage only fills /opt/thingsmapper; the rest of the package is added here (TDS-9.3).
tasks.register<Exec>("debPackage") {
    description = "Builds the .deb package with the files outside /opt/thingsmapper (Linux only)."
    group = "compose desktop"
    val input = layout.buildDirectory.dir("compose/binaries/main/deb")
    val output = layout.buildDirectory.dir("package")
    val packaging = file("packaging")
    val script = packaging.resolve("complete-deb.sh")
    dependsOn("packageDeb")
    inputs.dir(input)
    inputs.dir(packaging)
    outputs.dir(output)
    commandLine("bash", script.path, input.get().asFile.path, output.get().asFile.path)
}
