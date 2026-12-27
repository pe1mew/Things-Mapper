// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** The serial port of a receiver; 9600 baud is what such receivers start with (document 13 §2). */
public data class ReceiverPort(
    val path: String,
    val baud: Int = 9600,
)

/** A module that brings positions of one kind of receiver (ADR-0014 D6). */
public interface PositionSourceModule : InterfaceModule {
    override val kind: InterfaceKind get() = InterfaceKind.POSITION_SOURCE

    /** What the fixes of its sources carry. */
    public val label: PositionLabel

    /** Whether the user has to say on which port the receiver is; that of a phone has none. */
    public val hasPorts: Boolean get() = false

    /** The ports to choose from, found without opening one. */
    public fun ports(): List<String> = emptyList()

    /** What says about where the user is as long as the receiver searches; null where nothing can (FDS-4.1). */
    public val approximate: ((InterfaceDeps) -> PositionSource)? get() = null

    /** A source that runs when it is started; [port] is the choice of the user, null when there is none to make. */
    public fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ): PositionSource
}
