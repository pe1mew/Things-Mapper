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

thingsmapper {
    interfaces("node-unconnected", "position-serial", "source-chirpstack-mqtt", "source-tts-mqtt")
    interfaces("target-custom-v3", "target-custom-v4", "target-ttnmapper-chirpstack", "target-ttnmapper-tts")
}

kotlin.sourceSets.test { kotlin.srcDir("../common/test/kotlin") }
tasks.test { knowsShippedGroups(configurations.runtimeClasspath) }

// Draws the icons from the master drawing (04 GUI design, section 2.5)
val icon = sourceSets.create("icon")

// Measures the map renderer (WP-2.4); not part of the application. The phone runs the same scene
val mapTrial = sourceSets.create("mapTrial")
kotlin.sourceSets.named("mapTrial") { kotlin.srcDir("../../tools/map-trial/src/common/kotlin") }

dependencies {
    implementation("nl.pe1mew.thingsmapper:core")
    implementation("nl.pe1mew.thingsmapper:data")
    implementation("nl.pe1mew.thingsmapper:net")
    implementation("nl.pe1mew.thingsmapper:ui")
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    // The main thread for the models of the screens
    runtimeOnly(libs.coroutines.swing)
    // The keyring of the desktop, over D-Bus
    implementation(libs.dbus.java.core)
    runtimeOnly(libs.dbus.java.unixsocket)
    // The provisioning file
    implementation(libs.tomlj)
    testImplementation(kotlin("test"))
    testImplementation("nl.pe1mew.thingsmapper:testing")
    testImplementation(libs.coroutines.test)
    "iconImplementation"(libs.compose.ui)
    "mapTrialImplementation"("nl.pe1mew.thingsmapper:map")
    "mapTrialImplementation"("nl.pe1mew.thingsmapper:net")
    "mapTrialImplementation"(libs.compose.foundation)
    "mapTrialImplementation"(libs.compose.ui)
}

// No test uses the trial, so without this nobody would notice that it does not compile any more
tasks.named("check") { dependsOn(mapTrial.classesTaskName) }

tasks.register<JavaExec>("mapTrial") {
    description = "Measures the frame rate of the map with 20 000 points and lines (TC-P-03)."
    classpath = mapTrial.runtimeClasspath
    mainClass = "nl.pe1mew.thingsmapper.maptrial.MainKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jdk) }
}

// For a device without a build: the program with all it needs
tasks.register<Sync>("mapTrialFiles") {
    description = "Collects the files of the map trial in build/map-trial."
    from(mapTrial.runtimeClasspath)
    // Some files of androidx and org.jetbrains have the same name
    eachFile { path = if (name.endsWith(".jar")) "${file.parentFile.name}/$name" else "classes/$path" }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("map-trial"))
}

val iconMaster = rootDir.resolve("../design/gui/app-icon-master.svg")

fun registerDrawIcon(
    name: String,
    size: Int,
    output: Provider<RegularFile>,
) = tasks.register<JavaExec>(name) {
    description = "Draws the application icon as PNG of $size pixels from the master drawing."
    val master = iconMaster.path
    inputs.file(master).withPathSensitivity(PathSensitivity.NONE)
    inputs.property("size", size)
    outputs.file(output)
    classpath = icon.runtimeClasspath
    mainClass = "DrawIconKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jdk) }
    systemProperty("java.awt.headless", "true")
    argumentProviders.add { listOf(master, output.get().asFile.path, size.toString()) }
}

val linuxIcon = layout.buildDirectory.file("generated/icon/thingsmapper.png")
val drawIcon = registerDrawIcon("drawIcon", size = 512, linuxIcon)

// Run by the build phase of the Xcode project (app/ios/project.yml); git ignores the file
registerDrawIcon(
    "drawIosIcon",
    size = 1024,
    provider { layout.projectDirectory.file("../ios/ThingsMapper/Assets.xcassets/AppIcon.appiconset/AppIcon.png") },
)

// For app/android, which gets them as an artifact of this project
val androidIcons = layout.buildDirectory.dir("generated/android-icons")
val drawAndroidIcons =
    tasks.register<JavaExec>("drawAndroidIcons") {
        description = "Draws the layers of the application icon for Android from the master drawing."
        val master = iconMaster.path
        val folder = androidIcons
        inputs.file(master).withPathSensitivity(PathSensitivity.NONE)
        outputs.dir(folder)
        classpath = icon.runtimeClasspath
        mainClass = "DrawAndroidIconsKt"
        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jdk) }
        systemProperty("java.awt.headless", "true")
        argumentProviders.add { listOf(master, folder.get().asFile.path) }
    }
configurations.consumable("androidIcons") {
    outgoing.artifact(androidIcons) { builtBy(drawAndroidIcons) }
}

val gitSha = providers.gitSha()
val commitTime = providers.commitTime()

tasks.processResources {
    val values = mapOf("version" to version.toString(), "gitSha" to gitSha.get(), "builtAt" to commitTime.get())
    inputs.properties(values)
    filesMatching("build.properties") { expand(values) }
    from(drawIcon)
}

compose.desktop.application {
    mainClass = "nl.pe1mew.thingsmapper.desktop.MainKt"
    // The quick compiler only: the thorough one takes up to a processor core for minutes on a Pi 3B (TDS 9.3)
    jvmArgs += "-XX:TieredStopAtLevel=1"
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
        // The database, what the MQTT client does without the garbage collector, and the user id for D-Bus (TDS-5.4)
        modules("java.sql", "jdk.unsupported", "jdk.security.auth")
        // No target: only to try the bundled runtime on a Mac, where a version may not start with 0
        macOS { packageVersion = "1.0.0" }
        linux {
            // The menu entry is a file of the package (packaging/), not made by a script after installing
            debMaintainer = "pe1mew@users.noreply.github.com"
            appCategory = "utils"
            iconFile = linuxIcon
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
