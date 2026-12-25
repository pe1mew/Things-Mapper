// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** TC-PR-04. */
class ProfileFieldSpecTest {
    private val host =
        ProfileFieldRule(ProfileField.HOST, DetailLevel.BASIC, required = true, check = ProfileFieldSpec::checkHost)
    private val name = ProfileFieldRule(ProfileField.NETWORK_NAME, DetailLevel.BASIC)
    private val spec = ProfileFieldSpec(NetworkServerType.CHIRPSTACK_V4, listOf(host, name))

    @Test
    fun aHostHasNoSchemePortOrPath() {
        val good = listOf("localhost", "eu1.cloud.thethings.network", "192.168.1.10", "[2001:db8::1]", "my-server")
        good.forEach { assertNull(host.problem(it), it) }
        val wrong = listOf("https://a.nl", "a.nl:8883", "a.nl/x", "a b", "-a", "a..b", " a.nl")
        wrong.forEach { assertEquals(FieldProblem.HOST_FORMAT, host.problem(it), it) }
    }

    @Test
    fun onlyARequiredFieldMayNotBeEmpty() {
        assertEquals(FieldProblem.EMPTY, spec[ProfileField.HOST]?.problem(" "))
        assertNull(spec[ProfileField.NETWORK_NAME]?.problem(""))
        assertNull(spec[ProfileField.TENANT_ID])
    }

    @Test
    fun aPastedTextFillsItsField() {
        assertEquals(mapOf(ProfileField.HOST to "a@b"), spec.pasted(ProfileField.HOST, "a@b"))
    }
}
