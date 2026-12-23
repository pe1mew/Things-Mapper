// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Every module checks its dependencies (REQ-NF-046, REQ-NF-048, TC-LB-06).

val classpath = Regex("(compileClasspath|runtimeClasspath|compileKlibraries)$", RegexOption.IGNORE_CASE)

val checkModuleGraph =
    tasks.register<CheckModuleGraph>("checkModuleGraph") {
        group = "verification"
        description = "Checks that no interface module, LoRaWAN stack or radio driver is reached."
        module = project.name
        interfaceModules = project.interfaceModules()
        sources.from(fileTree("src") { include("**/*.kt") })
        configurations
            .filter { it.isCanBeResolved && classpath.containsMatchIn(it.name) }
            .forEach { graphs.add(it.incoming.resolutionResult.rootComponent) }
    }

pluginManager.withPlugin("base") {
    tasks.named("check") { dependsOn(checkModuleGraph) }
}
