// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UplinkAdapterTest {
    private class Adapter(
        override val type: NetworkServerType,
    ) : UplinkAdapter {
        override fun topics(profile: Profile) = emptyList<String>()

        override fun deviceOf(raw: RawMessage) = null

        override fun parse(
            raw: RawMessage,
            profile: Profile,
        ) = ParseResult.Ignored(IgnoreReason.NO_UPLINK)
    }

    private val adapter = Adapter(NetworkServerType.TTS_V3)

    @Test
    fun theRegistryFindsTheAdapterOfAProfile() {
        val registry = AdapterRegistry(listOf(adapter))
        assertSame<UplinkAdapter?>(adapter, registry[NetworkServerType.TTS_V3])
        assertNull(registry[NetworkServerType.CHIRPSTACK_V4])
        assertFailsWith<IllegalArgumentException> { AdapterRegistry(listOf(adapter, Adapter(adapter.type))) }
    }

    @Test
    fun acceptsTheNodesOfTheProfile() {
        val profile = Profile(ProfileId("p"), "p", adapter.type, "h", 1883, deviceIds = listOf("70B3D57ED0000001"))
        assertTrue(adapter.accepts(profile, "70b3d57ed0000001"))
        assertFalse(adapter.accepts(profile, "70b3d57ed0000002"))
        assertTrue(adapter.accepts(profile.copy(allNodes = true), "70b3d57ed0000002"))
    }

    /** TC-IN-06: no payload may end the session. */
    @Test
    fun onlyAJsonObjectIsAMessage() {
        fun read(bytes: ByteArray) = RawMessage("t", bytes, start).jsonObject()
        val wrong = listOf("", "{", "[]", "5", "hello", """{"a":}""", "[".repeat(100_000), "x".repeat(100_000))
        wrong.forEach { assertNull(read(it.encodeToByteArray()), it.take(20)) }
        assertNull(read(byteArrayOf(0x0A, 0x24, 0xFF.toByte(), 0x00, 0x80.toByte())))
        assertEquals(1, read("""{"a":1}""".encodeToByteArray())?.size)
    }
}
