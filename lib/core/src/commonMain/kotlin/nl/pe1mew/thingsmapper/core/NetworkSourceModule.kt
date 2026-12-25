// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** What a shell hands to its interface modules: the ports that they build on. */
public class InterfaceDeps(
    public val clock: Clock,
    public val mqtt: LinkTransport,
    /** When this mapper was made: a receiver that tells an earlier date is wrong (document 13 §4). */
    public val builtAt: EpochNanos,
)

/** A module that brings uplinks of one kind of network server (ADR-0014). */
public interface NetworkSourceModule : InterfaceModule {
    override val kind: InterfaceKind get() = InterfaceKind.NETWORK_SOURCE

    /** Its type is the type of the profiles that this module serves. */
    public val adapter: UplinkAdapter

    /** The form of such a profile. */
    public val fields: ProfileFieldSpec

    public fun config(profile: Profile): LinkConfig

    /** A new link for one session or one test of the connection. */
    public fun link(deps: InterfaceDeps): LinkPort

    /** Finds out what a key is for; null when this kind of server cannot tell. */
    public fun keyLookup(http: HttpPort): KeyLookup? = null

    /** The part of a session that listens to the nodes of the [profile]. */
    public fun bind(
        id: BindingId,
        profile: Profile,
        secret: Secret,
        outbox: OutboxPlan,
        deps: InterfaceDeps,
    ): Binding = Binding(id, profile, link(deps), config(profile), secret, adapter, outbox)
}

/** The configuration that all profiles with MQTT share. */
public fun UplinkAdapter.mqttConfig(
    profile: Profile,
    username: String?,
): LinkConfig =
    LinkConfig(
        host = profile.host,
        port = profile.port,
        tls = profile.tls,
        topics = topics(profile),
        username = username?.ifEmpty { null },
        caCertificate = profile.caCertificate,
        insecureAcknowledged = profile.insecureAcknowledged,
    )
