// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/** Writes the list of the interface modules of this build, the only source that names them (ADR-0014 D2). */
@CacheableTask
abstract class GenerateInstalledInterfaces : DefaultTask() {
    @get:Input
    abstract val modules: ListProperty<String>

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val entries = modules.get().joinToString("") { "\n            ${packageOf(it)}.${objectOf(it)}," }
        output.file("InstalledInterfaces.kt").get().asFile.writeText(
            """
            |package $GROUP.interfaces
            |
            |import $GROUP.core.InterfaceModule
            |
            |/** The interfaces of this build, from the list in its build file. Generated. */
            |internal object InstalledInterfaces {
            |    val all: List<InterfaceModule> =
            |        listOf($entries
            |        )
            |}
            |
            """.trimMargin(),
        )
    }
}
