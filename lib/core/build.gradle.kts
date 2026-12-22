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
