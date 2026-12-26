// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension

// What every shell has: its list of interface modules, as dependencies and as the
// generated object InstalledInterfaces (ADR-0014 D2).

plugins {
    id("thingsmapper.module-graph")
}

val shell = extensions.create<ShellInterfaces>("thingsmapper")

val known = interfaceModules()

fun checked(names: Collection<String>): List<String> {
    val unknown = names - known
    require(unknown.isEmpty()) { "$path lists unknown interface modules $unknown; lib/interfaces/ has $known" }
    return names.distinct()
}

val chosen = shell.interfaces.map(::checked)

fun chosenOf(flavour: String?) = shell.ofFlavours.map { checked(it[flavour].orEmpty()) }

val installedInterfaces =
    tasks.register<GenerateInstalledInterfaces>("generateInstalledInterfaces") {
        description = "Writes the object InstalledInterfaces from the list of the build file."
        modules = chosen
        output = layout.buildDirectory.dir("generated/interfaces")
    }

tasks.named<CheckModuleGraph>("checkModuleGraph") {
    allowed = chosen.zip(shell.ofFlavours) { all, some -> all + some.values.flatten() }
}

fun Configuration.dependOn(modules: Provider<List<String>>) =
    dependencies.addAllLater(modules.map { names -> names.map { project.dependencies.create("$GROUP:$it") } })

fun depend(configuration: String) = configurations.named(configuration) { dependOn(chosen) }

fun install(
    sourceSet: String,
    configuration: String,
) {
    extensions.getByType<KotlinProjectExtension>().sourceSets.named(sourceSet) {
        kotlin.srcDir(installedInterfaces)
    }
    depend(configuration)
}

pluginManager.withPlugin("org.jetbrains.kotlin.jvm") { install("main", "implementation") }
pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") { install("commonMain", "commonMainImplementation") }

// Every variant gets a task of its own, because Android gives each a folder of its own
pluginManager.withPlugin("com.android.application") {
    depend("implementation")
    val flavours = extensions.getByType<ApplicationExtension>().productFlavors
    flavours.configureEach {
        val flavour = name
        configurations.named { it == "${flavour}Implementation" }.configureEach { dependOn(chosenOf(flavour)) }
    }
    extensions.getByType<ApplicationAndroidComponentsExtension>().onVariants { variant ->
        val task =
            tasks.register<GenerateInstalledInterfaces>("generate${variant.name.replaceFirstChar(Char::uppercase)}Interfaces") {
                modules = chosen.zip(chosenOf(variant.flavorName)) { all, some -> all + some }
            }
        variant.sources.kotlin?.addGeneratedSourceDirectory(task, GenerateInstalledInterfaces::output)
    }
}
