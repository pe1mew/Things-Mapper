// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.PacketCue
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.map.Finger
import nl.pe1mew.thingsmapper.map.TileStore

/** Where the tiles of the map come from, and where they are kept. */
public class TileSupply(
    public val port: TilePort,
    public val store: TileStore,
)

/** What the application of a platform hands to the screens. */
public class Shell(
    public val mapper: Mapper,
    public val report: StartReport,
    public val tiles: TileSupply,
    public val isKiosk: Boolean = false,
    public val system: SystemParts = SystemParts(),
)

/** What the system of the device can do for the app, or wants of it. */
public class SystemParts(
    /** All fingers on a touch display whose windows get one of them only (TDS-7.3). */
    public val fingers: Flow<List<Finger>> = emptyFlow(),
    /** Null where the platform has no dialogs to choose a file in: then nothing that needs one is offered. */
    public val files: UserFiles? = null,
    /** Null where the system asks the user nothing. */
    public val rights: PhoneRights? = null,
    /** Null on a device that has none. */
    public val camera: CodeCamera? = null,
    /** Null where a packet makes no sound. */
    public val cue: PacketCue? = null,
)
