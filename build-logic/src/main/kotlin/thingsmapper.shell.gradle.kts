// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

// What every shell has: its list of interface modules, as dependencies and as the
// generated object InstalledInterfaces (ADR-0014 D2).

plugins {
    id("thingsmapper.module-graph")
}

val shell = extensions.create<ShellInterfaces>("thingsmapper")

val known = interfaceModules()
val chosen =
    shell.interfaces.map { names ->
        val unknown = names - known
        require(unknown.isEmpty()) { "$path lists unknown interface modules $unknown; lib/interfaces/ has $known" }
        names.distinct()
    }

val installedInterfaces =
    tasks.register<GenerateInstalledInterfaces>("generateInstalledInterfaces") {
        description = "Writes the object InstalledInterfaces from the list of the build file."
        modules = chosen
        output = layout.buildDirectory.dir("generated/interfaces")
    }

tasks.named<CheckModuleGraph>("checkModuleGraph") { allowed = chosen }

fun install(
    sourceSet: String,
    configuration: String,
) {
    extensions.getByType<KotlinProjectExtension>().sourceSets.named(sourceSet) {
        kotlin.srcDir(installedInterfaces)
    }
    configurations.named(configuration) {
        dependencies.addAllLater(chosen.map { names -> names.map { project.dependencies.create("$GROUP:$it") } })
    }
}

pluginManager.withPlugin("org.jetbrains.kotlin.jvm") { install("main", "implementation") }
pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") { install("commonMain", "commonMainImplementation") }
