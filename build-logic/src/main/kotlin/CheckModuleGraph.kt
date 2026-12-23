// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Checks what a module depends on, directly and through others:
 * - no interface module, except those a shell lists in its build file (REQ-NF-046, TC-LB-06);
 * - no LoRaWAN stack and no access to a radio (REQ-NF-048).
 * The sources of the module name no interface module either.
 */
abstract class CheckModuleGraph : DefaultTask() {
    @get:Input
    abstract val module: Property<String>

    @get:Input
    abstract val interfaceModules: SetProperty<String>

    /** The list of a shell; empty for a library. */
    @get:Input
    abstract val allowed: ListProperty<String>

    @get:Internal
    abstract val graphs: ListProperty<ResolvedComponentResult>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val forbidden = interfaceModules.get() - allowed.get().toSet() - module.get()
        val problems = sortedSetOf<String>()
        graphs.get().forEach { root ->
            walk(root) { component, path ->
                val name = component.moduleVersion?.let { "${it.group}:${it.name}" } ?: component.id.displayName
                if (component.id is ProjectComponentIdentifier && name.substringAfter(':') in forbidden) {
                    problems += "depends on the interface module ${name.substringAfter(':')} ($path)"
                }
                if (RADIO.containsMatchIn(name)) problems += "depends on a LoRaWAN stack or radio driver: $name ($path)"
            }
        }
        val others = interfaceModules.get() - module.get()
        sources.forEach { file ->
            val text = file.readText()
            others.filter { Regex("""\b${Regex.escape(packageOf(it))}\b""").containsMatchIn(text) }.forEach {
                problems += "${file.name} names the interface module $it"
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "${module.get()} breaks the rules for modules (ADR-0014, ADR-0016):\n" +
                    problems.joinToString("\n") { "- $it" },
            )
        }
    }

    private fun walk(
        root: ResolvedComponentResult,
        visit: (ResolvedComponentResult, String) -> Unit,
    ) {
        val seen = mutableSetOf(root.id)
        val queue = ArrayDeque(listOf(root to module.get()))
        while (queue.isNotEmpty()) {
            val (component, path) = queue.removeFirst()
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().map { it.selected }.forEach {
                if (seen.add(it.id)) {
                    val longer = "$path > ${it.moduleVersion?.name}"
                    visit(it, longer)
                    queue += it to longer
                }
            }
        }
    }

    private companion object {
        /** LoRaWAN stacks, LoRa chips, and libraries that reach a radio over SPI or GPIO. */
        val RADIO =
            Regex("""lora-?(wan|mac)|\blmic\b|basic-?mac|sx1[23]\d\d|rfm9\d|pi4j|diozero|\b(spi|spidev|gpio|gpiod)\b""", RegexOption.IGNORE_CASE)
    }
}
