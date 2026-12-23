// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.InterfaceModule
import kotlin.test.Test
import kotlin.test.assertEquals

/** What holds for the object that every interface module exports (ADR-0014). */
public abstract class InterfaceModuleContract {
    protected abstract val module: InterfaceModule

    /** The first part of the name tells the user of a build file what the module is. */
    @Test
    public fun nameStartsWithTheKind() {
        assertEquals(module.kind.prefix, module.id.value.substringBefore('-'))
    }

    /** A refused profile names the module by its id, so the id must be the name in the build file. */
    @Test
    public fun objectIsNamedAfterTheId() {
        val expected =
            module.id.value
                .split('-')
                .joinToString("", postfix = "Module") { it.replaceFirstChar(Char::uppercase) }
        assertEquals(expected, module::class.simpleName)
    }
}
