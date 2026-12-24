// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// Opens the whole repository as one project in the IDE (ADR-0009 D1).
// Each build also works on its own: ./gradlew -p lib check
rootProject.name = "things-mapper"

includeBuild("lib")
includeBuild("app")
includeBuild("tools/replay")
