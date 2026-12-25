// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

public data class DeviceIds(
    val appId: String?,
    val devId: String?,
    val devEui: Eui?,
)

/** By which the profile and the user know a node; null when the message does not say. */
internal fun DeviceIds.name(): String? = devId ?: devEui?.value

public enum class Modulation {
    LORA,
    FSK,
    LR_FHSS,
}

public data class RadioParams(
    val frequency: Hz? = null,
    val modulation: Modulation? = null,
    val bandwidth: Hz? = null,
    val spreadingFactor: Int? = null,
    val bitRate: Long? = null,
    val codingRate: String? = null,
)

/** The reception of an uplink by one antenna of a gateway. */
public data class Reception(
    /** As delivered (REQ-F-047). */
    val gatewayId: String,
    val networkId: String? = null,
    val gatewayEui: Eui? = null,
    val antennaIndex: Int? = null,
    val time: EpochNanos? = null,
    /** Counter of the gateway in µs. */
    val timestamp: Long? = null,
    val fineTimestamp: Long? = null,
    val encryptedFineTimestamp: String? = null,
    val encryptedFineTimestampKeyId: String? = null,
    val channelIndex: Int? = null,
    val rssi: Dbm? = null,
    val signalRssi: Dbm? = null,
    val snr: Db? = null,
    val location: GatewayLocation? = null,
    val description: String? = null,
    val viaPacketBroker: Boolean = false,
) {
    val level: Dbm? get() = Level.of(rssi, snr)
}

public enum class MeasurementFlag {
    DUPLICATE,
    LATE,
    TIME_ESTIMATED,

    /** No usable reception time: placed where the app was when the message arrived. */
    TIME_AT_ARRIVAL,
    TIME_UNSYNCED,
}

/** An uplink as a protocol adapter reads it from the message of a network server (FDS §3.2). */
public data class ParsedUplink(
    val device: DeviceIds,
    /** The network's time that uploads carry. */
    val time: EpochNanos,
    /** When the network received the uplink; decides the position (FDS-4.3). */
    val receptionTime: EpochNanos?,
    val radio: RadioParams,
    /** May be empty: the network received the uplink, but names no gateway (REQ-F-044). */
    val receptions: List<Reception>,
    val nodePosition: NodePosition,
    val networkId: String? = null,
    val fPort: Int? = null,
    val fCnt: Long? = null,
    val timeEstimated: Boolean = false,
)

/** An uplink with its place, as it is stored, drawn, exported and uploaded (FDS §3.1). */
public data class Measurement(
    val id: MeasurementId,
    val sessionId: SessionId,
    val bindingId: BindingId,
    val receivedAt: EpochNanos,
    val networkId: String?,
    val device: DeviceIds,
    val time: EpochNanos,
    val receptionTime: EpochNanos?,
    val fPort: Int?,
    val fCnt: Long?,
    val radio: RadioParams,
    val position: Position?,
    val positionAgeMs: Long?,
    /** Only for a node that sends its own position. */
    val noPositionReason: NoPositionReason?,
    val deliveryDelayMs: Long?,
    val receptions: List<Reception>,
    val bestLevel: Dbm?,
    /** At least one reception, and all of them through Packet Broker (FDS §3.3 rule 4). */
    val pbOnly: Boolean,
    val experiment: String?,
    val flags: Set<MeasurementFlag>,
) {
    /** This measurement with its final place; what does not depend on the track stays as it is. */
    internal fun settledBy(placement: Placement): Measurement =
        copy(position = placement.position, positionAgeMs = placement.positionAgeMs)

    /** This measurement with the [receptions] of a copy of the same uplink (FDS-3.5). */
    internal fun with(receptions: List<Reception>): Measurement {
        val all = this.receptions + receptions
        return copy(receptions = all, bestLevel = all.bestLevel(), pbOnly = all.allThroughPacketBroker())
    }

    public companion object {
        /** Joins an [uplink] with its [placement] and applies the rules for level, Packet Broker and experiment. */
        public fun of(
            uplink: ParsedUplink,
            placement: Placement,
            session: Session,
            origin: Origin,
        ): Measurement =
            Measurement(
                id = origin.id,
                sessionId = session.id,
                bindingId = origin.bindingId,
                receivedAt = origin.receivedAt,
                networkId = uplink.networkId,
                device = uplink.device,
                time = uplink.time,
                receptionTime = uplink.receptionTime,
                fPort = uplink.fPort,
                fCnt = uplink.fCnt,
                radio = uplink.radio,
                position = placement.position,
                positionAgeMs = placement.positionAgeMs,
                noPositionReason = placement.noPositionReason,
                deliveryDelayMs = placement.deliveryDelayMs,
                receptions = uplink.receptions,
                bestLevel = uplink.receptions.bestLevel(),
                pbOnly = uplink.receptions.allThroughPacketBroker(),
                experiment = session.experimentName,
                flags =
                    buildSet {
                        addAll(placement.flags)
                        if (uplink.timeEstimated) add(MeasurementFlag.TIME_ESTIMATED)
                    },
            )
    }

    /** What the pipeline knows of a message besides its content. */
    public data class Origin(
        val id: MeasurementId,
        val bindingId: BindingId,
        val receivedAt: EpochNanos,
    )
}

private fun List<Reception>.bestLevel() = mapNotNull { it.level }.maxOrNull()

private fun List<Reception>.allThroughPacketBroker() = isNotEmpty() && all { it.viaPacketBroker }
