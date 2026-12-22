// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlin.test.Test
import kotlin.test.assertTrue

class BuildInfoTest {
    @Test
    fun namesVersionAndCommit() {
        val line = BuildInfo.toString()
        assertTrue(Regex("""Things Mapper \d+\.\d+\.\d+(-SNAPSHOT)? \([0-9a-f]{7,40}(-dirty)?\)""").matches(line), line)
    }
}
