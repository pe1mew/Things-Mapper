// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.Project
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty

internal const val GROUP = "nl.pe1mew.thingsmapper"

/** The block `thingsmapper { interfaces("node-unconnected") }` in the build file of a shell (ADR-0014 D2). */
abstract class ShellInterfaces {
    abstract val interfaces: ListProperty<String>

    /** By product flavour of the Android application, such as `play`. */
    abstract val ofFlavours: MapProperty<String, List<String>>

    fun interfaces(vararg names: String) {
        interfaces.addAll(names.toList())
    }

    /** Only in the variants of this [flavour], after the others (TDS-9.5). */
    fun interfacesOf(
        flavour: String,
        vararg names: String,
    ) {
        ofFlavours.put(flavour, names.toList())
    }
}

/** The names of all interface modules: the folders in `lib/interfaces/`, seen from `lib/` and from `app/`. */
internal fun Project.interfaceModules(): Set<String> =
    rootDir
        .resolve("../lib/interfaces")
        .listFiles { folder -> folder.resolve("build.gradle.kts").isFile }
        .orEmpty()
        .map { it.name }
        .toSortedSet()

/** `source-tts-mqtt` has its code in the package `nl.pe1mew.thingsmapper.source.tts.mqtt`. */
internal fun packageOf(module: String) = "$GROUP.${module.replace('-', '.')}"

/** `source-tts-mqtt` exports the object `SourceTtsMqttModule`. */
internal fun objectOf(module: String) =
    module.split('-').joinToString("", postfix = "Module") { it.replaceFirstChar(Char::uppercase) }
