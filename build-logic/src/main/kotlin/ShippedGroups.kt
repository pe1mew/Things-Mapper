// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import org.gradle.api.NamedDomainObjectProvider
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.tasks.testing.Test

/**
 * Whose work goes into the app: a test compares it with the list that About shows (04 GUI design, SCR-11).
 * The test finds the Maven groups in the system property `shippedGroups`.
 */
fun Test.knowsShippedGroups(classpath: NamedDomainObjectProvider<out Configuration>) {
    val groups = classpath.flatMap { it.incoming.resolutionResult.rootComponent }.map(::groups)
    inputs.property("shippedGroups", groups)
    jvmArgumentProviders.add { listOf("-DshippedGroups=${groups.get()}") }
}

private fun groups(root: ResolvedComponentResult): String {
    val seen = mutableSetOf(root)
    val waiting = ArrayDeque(seen)
    while (waiting.isNotEmpty()) {
        val next = waiting.removeFirst().dependencies.filterIsInstance<ResolvedDependencyResult>()
        next.map { it.selected }.filterTo(waiting) { seen.add(it) }
    }
    return seen.mapNotNull { (it.id as? ModuleComponentIdentifier)?.group }.toSortedSet().joinToString(",")
}
