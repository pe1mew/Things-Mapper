// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for a library in lib/ that draws with Compose: that of every library, with the source set
// `skiko` for what desktop and iOS share, because both draw with Skia and Android does not.

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("thingsmapper.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                withIosArm64()
                withIosSimulatorArm64()
            }
        }
    }
}
