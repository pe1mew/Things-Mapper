// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.Binding
import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.OutboxPlan
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.UplinkAdapter

/** An adapter whose messages are the uplinks themselves. */
public class ScriptedAdapter(
    public override val type: NetworkServerType = NetworkServerType.TTS_V3,
) : UplinkAdapter {
    private val results = mutableListOf<ParseResult>()

    public fun message(
        device: String?,
        result: ParseResult,
        receivedAt: EpochNanos,
    ): RawMessage {
        results += result
        return RawMessage(device, "${results.lastIndex}".encodeToByteArray(), receivedAt)
    }

    public override fun topics(profile: Profile): List<String> = profile.deviceIds

    public override fun deviceOf(raw: RawMessage): String? = raw.topic

    public override fun parse(
        raw: RawMessage,
        profile: Profile,
    ): ParseResult = results[raw.payload.decodeToString().toInt()]
}

/** Every session gets a new link, in [links]. */
public class ScriptedNetwork(
    private val needsSecret: Boolean = true,
) : NetworkSourceModule {
    public override val id = InterfaceId("source-fake")
    public override val adapter = ScriptedAdapter()
    public override val fields: ProfileFieldSpec
        get() =
            ProfileFieldSpec(
                adapter.type,
                listOf(ProfileFieldRule(ProfileField.SECRET, DetailLevel.BASIC, needsSecret)),
            )
    public val links = mutableListOf<ScriptedLink>()
    public val secrets = mutableListOf<Secret>()

    public override fun config(profile: Profile) =
        LinkConfig(profile.host, profile.port, profile.tls, adapter.topics(profile))

    public override fun link(deps: InterfaceDeps): LinkPort = ScriptedLink().also { links += it }

    public override fun bind(
        id: BindingId,
        profile: Profile,
        secret: Secret,
        outbox: OutboxPlan,
        deps: InterfaceDeps,
    ): Binding {
        secrets += secret
        return super.bind(id, profile, secret, outbox, deps)
    }
}

/** Every port has a source of its own, in [sources]. */
public class ScriptedReceivers : PositionSourceModule {
    public override val id = InterfaceId("position-fake")
    public override val label = PositionLabel.NMEA
    public val sources = mutableMapOf<ReceiverPort?, ScriptedPositionSource>()

    public override fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ) = sources.getOrPut(port) { ScriptedPositionSource() }
}
