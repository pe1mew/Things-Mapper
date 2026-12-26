// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import kotlinx.coroutines.Dispatchers
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.ReceiverPort
import java.io.File

/** A receiver on a shield or on USB that sends NMEA (TDS-3.31, document 13). */
public object PositionSerialModule : PositionSourceModule {
    override val id: InterfaceId = InterfaceId("position-serial")
    override val label: PositionLabel = PositionLabel.NMEA
    override val hasPorts: Boolean = true

    override fun ports(): List<String> = ports(File("/dev"))

    override fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ): PositionSource {
        requireNotNull(port) { "a receiver on a serial port needs the port" }
        return NmeaSerialSource(deps.clock, deps.builtAt, Dispatchers.IO) { openPort(port) }
    }
}

/** The shield, and what is on USB by its lasting name. A look at the names disturbs no device. */
internal fun ports(devices: File): List<String> {
    val shield = devices.resolve("serial0").takeIf(File::exists)
    val usb =
        devices
            .resolve("serial/by-id")
            .listFiles()
            .orEmpty()
            .sorted()
    return (listOfNotNull(shield) + usb).map(File::getPath)
}
