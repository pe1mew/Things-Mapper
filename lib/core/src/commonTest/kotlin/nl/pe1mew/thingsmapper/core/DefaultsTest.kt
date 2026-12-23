// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a new object holds until somebody decides otherwise. */
class DefaultsTest {
    @Test
    fun aNewProfileIsEncryptedAndHasNoModeForItsNodes() {
        val profile = Profile(ProfileId("p1"), "TTN", NetworkServerType.TTS_V3, "eu1.cloud.thethings.network", 8883)
        assertTrue(profile.tls)
        assertFalse(profile.insecureAcknowledged)
        assertFalse(profile.allNodes)
        assertNull(profile.positionModes["node-1"])
        assertNull(profile.secretRef)
    }

    @Test
    fun aNewItemWasNeverTried() {
        val item = OutboxItem(MeasurementId("m1"), TargetId.CUSTOM, OutboxState.PENDING, nextAttemptAt = start)
        assertEquals(0, item.attempts)
        assertEquals(0, item.sendableMs)
        assertNull(item.checkResult)
    }

    @Test
    fun aNewTargetIsNotPaused() {
        val state = TargetState(TargetId.TTNMAPPER)
        assertEquals(0, state.failuresInARow)
        assertNull(state.pausedSince)
        assertNull(state.pauseReason)
    }

    /** FDS-3.1: a Raspberry Pi with a wrong clock recovers by itself when the clock is set. */
    @Test
    fun aRefusedCertificateDoesNotEndTheSession() {
        assertIs<LinkError.Transient>(LinkError.Certificate(subject = "CN=broker", issuer = "CN=home"))
        assertIs<LinkError.Terminal>(LinkError.NotAuthorised)
    }
}
