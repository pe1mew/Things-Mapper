// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FixedValuesTest {
    private val stored = MemorySettings()
    private val storedSecrets = MemorySecrets()
    private val values = FixedValues()

    @Test
    fun theFileWinsAndIsNeverStored() =
        runTest {
            stored.set(UploadSettings.wifiOnly, false)
            stored.set(ReceiverSettings.baud, 4800)
            values[UploadSettings.wifiOnly] = true
            val settings = values.over(stored)
            assertTrue(settings.observe(UploadSettings.wifiOnly).value)
            assertEquals(4800, settings.observe(ReceiverSettings.baud).value)
            assertTrue(UploadSettings.wifiOnly in values)
            assertFalse(ReceiverSettings.baud in values)
            assertFailsWith<IllegalStateException> { settings.set(UploadSettings.wifiOnly, false) }
            settings.set(ReceiverSettings.baud, 38400)
            assertEquals(38400, stored.observe(ReceiverSettings.baud).value)
            assertFalse(stored.observe(UploadSettings.wifiOnly).value)
        }

    @Test
    fun aSecretOfTheFileStaysInMemory() =
        runTest {
            val ref = SecretRef("a")
            val other = SecretRef("b")
            storedSecrets.put(ref, Secret("old"))
            values[ref] = Secret("new")
            val secrets = values.over(storedSecrets)
            assertEquals(Secret("new"), secrets.get(ref))
            assertFailsWith<IllegalStateException> { secrets.put(ref, Secret("x")) }
            assertFailsWith<IllegalStateException> { secrets.delete(ref) }
            assertEquals(Secret("old"), storedSecrets.get(ref))
            secrets.put(other, Secret("mine"))
            assertEquals(Secret("mine"), storedSecrets.get(other))
            secrets.delete(other)
            assertEquals(null, secrets.get(other))
        }

    @Test
    fun aCustomEndpointFromTheFile() =
        runTest {
            val headers = listOf(HttpHeader("X-Experiment", Secret("{experiment}")))
            EndpointInput(Secret("https://example.org/in"), EndpointAuth.BASIC, Secret("me:pass"), headers).fix(values)
            val endpoint = CustomEndpoint(values.over(stored), values.over(storedSecrets))
            val target = assertNotNull(endpoint.read())
            assertEquals("https://example.org/in", target.url.reveal())
            assertEquals(listOf("Authorization", "X-Experiment"), target.headers.map { it.name })
            assertEquals(emptySet(), storedSecrets.names)
            assertFailsWith<IllegalArgumentException> { EndpointInput(Secret("http://example.org")).fix(values) }
        }

    @Test
    fun aValueOutOfItsRangeCountsAsTheNearest() =
        runTest {
            assertEquals(SessionSettings(), MappingSettings.read(stored))
            stored.set(MappingSettings.freshnessWindow, 4)
            stored.set(MappingSettings.liveThreshold, 1000)
            stored.set(MappingSettings.mergeDuplicates, true)
            val read = MappingSettings.read(stored)
            assertEquals(
                5 to 60L,
                read.position.run {
                    freshnessWindow.inWholeSeconds.toInt() to
                        liveThreshold.inWholeSeconds
                },
            )
            assertTrue(read.mergeDuplicates)
        }

    /** The rule of TC-SO-12. */
    @Test
    fun whatIsShown() {
        for (showAll in listOf(false, true)) {
            for (isDefault in listOf(false, true)) assertTrue(DetailLevel.BASIC.isShown(showAll, isDefault))
        }
        assertFalse(DetailLevel.ALL.isShown(showAll = false, isDefault = true))
        assertTrue(DetailLevel.ALL.isShown(showAll = true, isDefault = true))
        assertTrue(DetailLevel.ALL.isShown(showAll = false, isDefault = false))
    }
}
