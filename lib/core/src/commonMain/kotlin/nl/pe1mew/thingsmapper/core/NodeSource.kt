// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** A module for one kind of node (ADR-0014 D4). */
public interface NodeModule : InterfaceModule {
    override val kind: InterfaceKind get() = InterfaceKind.NODE

    public fun nodes(profile: Profile): NodeSource
}

/** What the mapper knows of its nodes. What a connected node reports follows with WP-4.5 (document 11). */
public interface NodeSource {
    public val nodes: List<NodeIdentity>
}

public data class NodeIdentity(
    /** The device id or EUI by which the network server knows it. */
    val device: String,
    /** Null until its first uplink tells (FDS-4.6). */
    val mode: NodeMode?,
)
