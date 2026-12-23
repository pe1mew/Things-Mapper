// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Puts the test messages into the object `Fixtures`: tests on iOS cannot read files of the repository. */
@CacheableTask
abstract class GenerateFixtures : DefaultTask() {
    /** Folders with one JSON file per message; each folder becomes a map from file name to message. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val folders: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val maps =
            folders.files.sortedBy { it.name }.joinToString("\n") { folder ->
                val name = folder.name.split('-').joinToString("") { it.replaceFirstChar(Char::uppercase) }
                val files = folder.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
                val entries = files.joinToString("") { "\n        ${literal(it.nameWithoutExtension)} to ${literal(it.readText())}," }
                "    public val ${name.replaceFirstChar(Char::lowercase)}: Map<String, String> = mapOf($entries\n    )"
            }
        output.file("Fixtures.kt").get().asFile.writeText(
            "package $GROUP.testing\n\n/** Messages of network servers, by the name of their file. Generated. */\n" +
                "public object Fixtures {\n$maps\n}\n",
        )
    }

    private fun literal(text: String) =
        text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace("\n", "\\n")
            .let { "\"$it\"" }
}
