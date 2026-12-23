// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.apple-framework")
}

thingsmapper {
    interfaces("node-unconnected")
}

// The Xcode project passes the edition of its target (ADR-0010 D4)
val edition = providers.gradleProperty("thingsmapper.edition").orElse("free").get()
require(edition in setOf("free", "paid")) { "thingsmapper.edition is free or paid, not '$edition'" }

val buildInfo =
    tasks.register<Copy>("generateBuildInfo") {
        description = "Writes version, commit and edition into a Kotlin object."
        val values = mapOf("version" to version.toString(), "gitSha" to providers.gitSha().get(), "edition" to edition)
        inputs.properties(values)
        from("BuildInfo.kt.template") {
            rename { it.removeSuffix(".template") }
            expand(values)
        }
        into(layout.buildDirectory.dir("generated/buildInfo"))
    }

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ThingsMapperKit"
            isStatic = true
            binaryOption("bundleId", "nl.pe1mew.thingsmapper.kit")
        }
    }
    sourceSets {
        iosMain {
            kotlin.srcDir(buildInfo)
            dependencies { implementation("nl.pe1mew.thingsmapper:core") }
        }
        iosTest.dependencies { implementation(kotlin("test")) }
    }
}
