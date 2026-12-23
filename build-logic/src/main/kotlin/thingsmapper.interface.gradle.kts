// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Convention for the interface modules in lib/interfaces/ (ADR-0014 D1): a library that
// exports one InterfaceModule, named after the module, and passes its contract tests.

plugins {
    id("thingsmapper.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies { api(project(":core")) }
        commonTest.dependencies { implementation(project(":testing")) }
    }
}
