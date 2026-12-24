// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

plugins {
    id("thingsmapper.library")
}

kotlin {
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    sourceSets.commonMain.dependencies {
        // Flow and StateFlow are part of the ports (TDS-4.2)
        api(libs.coroutines.core)
        // The adapters hand the payload that the network server decoded to PayloadPosition (TDS-4.4)
        api(libs.serialization.json)
    }
    // Stores in memory and ports that follow a script; it depends on this module's main code only
    sourceSets.commonTest.dependencies { implementation(project(":testing")) }
}

// REQ-NF-041: line coverage of the core at least 80 %
kover {
    reports {
        verify {
            rule {
                minBound(80)
            }
        }
    }
}
