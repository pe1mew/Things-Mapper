// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.core.UploadActivity
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import nl.pe1mew.thingsmapper.testing.exampleFix
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** TC-IS-01 and TC-IS-06: every state of 04 GUI design, section 2.4, with its text and colour. */
class IndicatorsTest {
    private val profile =
        Profile(
            ProfileId("p"),
            "my-app",
            NetworkServerType.TTS_V3,
            "eu1.example.org",
            8883,
            deviceIds = listOf("mapper-01"),
        )

    /** [brief] is what the bar says when there is little room; without it that is the state. */
    private fun Indicator.says(
        text: String,
        tone: Tone,
        brief: String = state.shown,
    ) = assertEquals(Triple(text, tone, brief), Triple(full.shown, this.tone, this.brief.shown))

    @Test
    fun link() {
        val lost = LinkError.Transport(TransportProblem.LOST, "")
        linkIndicator(null, emptyList()).says("no profile", Tone.NEUTRAL)
        linkIndicator(profile.copy(deviceIds = emptyList()), emptyList()).says("my-app · no node", Tone.NEUTRAL)
        val everyNode = profile.copy(deviceIds = emptyList(), allNodes = true)
        linkIndicator(everyNode, emptyList()).says("my-app · ready", Tone.NEUTRAL, "my-app")
        linkIndicator(profile, emptyList()).says("my-app · ready", Tone.NEUTRAL, "my-app")
        for (state in listOf(LinkState.Disconnected, LinkState.Connecting, LinkState.Subscribing)) {
            linkIndicator(profile, listOf(state)).says("my-app · connecting", Tone.NEUTRAL)
        }
        linkIndicator(profile, listOf(LinkState.Connected)).says("my-app · connected", Tone.OK, "my-app")
        linkIndicator(profile, listOf(LinkState.Backoff(lost, 3))).says("my-app · reconnecting 3", Tone.WARN)
        linkIndicator(profile, listOf(LinkState.Failed(LinkError.NotAuthorised))).says("my-app · error", Tone.ERROR)
        linkIndicator(profile, emptyList(), hasFailed = true).says("my-app · error", Tone.ERROR)
    }

    @Test
    fun theWorstOfSeveralLinksCounts() {
        val waits = LinkState.Backoff(LinkError.Transport(TransportProblem.LOST, ""), 2)
        val refused = LinkState.Failed(LinkError.NotAuthorised)
        linkIndicator(profile, listOf(LinkState.Connected, waits)).says("my-app · reconnecting 2", Tone.WARN)
        linkIndicator(profile, listOf(LinkState.Connected, waits, refused)).says("my-app · error", Tone.ERROR)
        linkIndicator(
            profile,
            listOf(LinkState.Connected, LinkState.Connecting),
        ).says("my-app · connecting", Tone.NEUTRAL)
    }

    @Test
    fun position() {
        val fix = exampleFix(0).copy(source = PositionLabel.GPS, accuracyM = 4.25, satellites = 11)

        fun indicator(state: PositionState) = positionIndicator(state, exampleTime(14))
        indicator(PositionState.Searching).says("searching", Tone.NEUTRAL)
        indicator(PositionState.Current(fix)).says("4 m · 11 sat", Tone.OK, "4 m")
        indicator(PositionState.Current(fix.copy(accuracyM = 10.0))).says("10 m · 11 sat", Tone.OK, "10 m")
        indicator(PositionState.Current(fix.copy(accuracyM = 23.0))).says("23 m · 11 sat", Tone.WARN, "23 m")
        indicator(PositionState.Current(fix.copy(satellites = null))).says("4 m", Tone.OK, "4 m")
        indicator(PositionState.Current(fix.copy(accuracyM = null))).says("accuracy unknown", Tone.WARN)
        indicator(PositionState.Stale(fix)).says("stale 14 s", Tone.WARN)
        val fixed = fix.copy(source = PositionLabel.MANUAL, accuracyM = null, satellites = null)
        indicator(PositionState.Current(fixed)).says("fixed position", Tone.OK)
        for (problem in listOf(null, SourceProblem.NOT_CONNECTED, SourceProblem.UNREADABLE)) {
            indicator(PositionState.NoSource(problem)).says("no source", Tone.NEUTRAL)
        }
        for (problem in listOf(SourceProblem.NO_PERMISSION, SourceProblem.SWITCHED_OFF)) {
            indicator(PositionState.NoSource(problem)).says("location off", Tone.WARN)
        }
        positionIndicator(
            PositionState.Current(fix),
            exampleTime(1),
            poorAboveM = 4.0,
        ).says("4 m · 11 sat", Tone.WARN, "4 m")
    }

    @Test
    fun positionOfTheNode() {
        nodePositionIndicator(null).says("node", Tone.NEUTRAL)
        nodePositionIndicator(NodePosition.Found(52.0, 5.0, satellites = 9)).says("node · 9 sat", Tone.OK)
        nodePositionIndicator(NodePosition.Found(52.0, 5.0)).says("node", Tone.OK)
        nodePositionIndicator(NodePosition.Missing(NoPositionReason.NO_FIX)).says("no position", Tone.WARN)
    }

    private fun packet(
        vararg rssi: Double?,
        change: Measurement.() -> Measurement = { this },
    ): Measurement {
        val receptions = rssi.map { Reception("gw", rssi = it?.let(::Dbm)) }
        return exampleMeasurement(receptions = receptions).copy(pbOnly = false, flags = emptySet()).change()
    }

    private fun late(delay: Long) =
        packet(-102.0) { copy(flags = setOf(MeasurementFlag.LATE), deliveryDelayMs = delay) }

    @Test
    fun lastPacket() {
        packetIndicator(null, 0.seconds).says("— no packet", Tone.NEUTRAL)
        packetIndicator(packet(-104.0, -97.0, null), 12.seconds).says("12 s · −97 dBm · 3 GW", Tone.NEUTRAL, "−97 dBm")
        packetIndicator(packet(null), 12.seconds).says("12 s · 1 GW", Tone.NEUTRAL, "1 GW")
        packetIndicator(packet(), 12.seconds).says("12 s · no gateway", Tone.NEUTRAL, "no gateway")
        packetIndicator(
            packet(-118.0) { copy(pbOnly = true) },
            12.seconds,
        ).says("PB only · −118 dBm", Tone.NEUTRAL, "−118 dBm")
        packetIndicator(packet(-97.0), 5.minutes).says("5 min · −97 dBm · 1 GW", Tone.NEUTRAL, "−97 dBm")
        packetIndicator(packet(-97.0), 5.minutes + 1.seconds).says("5 min · −97 dBm · 1 GW", Tone.WARN, "5 min")
        packetIndicator(
            packet(-97.0),
            61.seconds,
            alertAfter = 1.minutes,
        ).says("1 min · −97 dBm · 1 GW", Tone.WARN, "1 min")
    }

    @Test
    fun aLatePacketTellsItsDelay() {
        packetIndicator(late(45_000), 2.seconds).says("late 45 s · −102 dBm", Tone.WARN, "late 45 s")
        // One of 1 s is not late, and the core has not marked it
        val punctual = packet(-102.0) { copy(deliveryDelayMs = 1000) }
        packetIndicator(punctual, 2.seconds).says("2 s · −102 dBm · 1 GW", Tone.NEUTRAL, "−102 dBm")
    }

    private fun status(
        activity: UploadActivity,
        waiting: Int = 0,
        target: TargetId = TargetId.TTNMAPPER,
    ) = UploadStatus(TargetState(target), activity, waiting, exampleTime(30))

    @Test
    fun upload() {
        fun indicator(
            activity: UploadActivity,
            waiting: Int = 0,
            rejected: Int = 0,
        ) = uploadIndicator(status(activity, waiting), rejected, EXAMPLE_START)
        uploadIndicator(emptyMap(), emptyMap(), EXAMPLE_START).says("upload off", Tone.NEUTRAL)
        indicator(UploadActivity.OFF).says("upload off", Tone.NEUTRAL)
        indicator(UploadActivity.OFF, rejected = 2).says("upload off", Tone.NEUTRAL)
        indicator(UploadActivity.IDLE).says("queue 0", Tone.OK, "0")
        indicator(UploadActivity.SENDING, 4).says("sending 4", Tone.NEUTRAL, "4")
        indicator(UploadActivity.RETRYING, 4).says("retry in 30 s", Tone.WARN)
        indicator(UploadActivity.WAITING_FOR_NETWORK, 4).says("no network 4", Tone.WARN)
        indicator(UploadActivity.WAITING_FOR_WIFI, 4).says("waiting for Wi-Fi 4", Tone.NEUTRAL)
        indicator(UploadActivity.PAUSED, 4).says("paused", Tone.WARN)
        indicator(UploadActivity.IDLE, rejected = 2).says("rejected 2", Tone.ERROR)
        val overdue = uploadIndicator(status(UploadActivity.RETRYING, 1), 0, exampleTime(31))
        overdue.says("retry in 0 s", Tone.WARN)
    }

    /** FDS-9.1 gives the order; the detail shows each target by itself. */
    @Test
    fun theMoreSeriousOfTwoTargetsCounts() {
        val texts =
            listOf(
                UploadActivity.PAUSED to "paused",
                UploadActivity.WAITING_FOR_NETWORK to "no network 4",
                UploadActivity.WAITING_FOR_WIFI to "waiting for Wi-Fi 4",
                UploadActivity.RETRYING to "retry in 30 s",
                UploadActivity.SENDING to "sending 4",
                UploadActivity.IDLE to "queue 4",
                UploadActivity.OFF to "upload off",
            )
        assertEquals(UploadActivity.entries.toSet(), texts.map { it.first }.toSet())
        for ((index, worse) in texts.withIndex()) {
            for (other in texts.drop(index)) {
                val ours = status(worse.first, 4)
                val mine = status(other.first, 4, TargetId.CUSTOM)
                val both = mapOf(TargetId.CUSTOM to mine, TargetId.TTNMAPPER to ours)
                assertEquals(worse.second, uploadIndicator(both, emptyMap(), EXAMPLE_START).state.shown)
                val refused = uploadIndicator(both, mapOf(TargetId.CUSTOM to 2, TargetId.TTNMAPPER to 1), EXAMPLE_START)
                val expected =
                    when {
                        other.first != UploadActivity.OFF -> "rejected 2"
                        worse.first != UploadActivity.OFF -> "rejected 1"
                        else -> "upload off"
                    }
                assertEquals(expected, refused.state.shown, "${worse.first} and ${other.first}")
            }
        }
    }
}
