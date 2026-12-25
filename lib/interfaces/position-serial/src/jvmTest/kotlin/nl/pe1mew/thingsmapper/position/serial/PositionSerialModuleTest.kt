// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import nl.pe1mew.thingsmapper.core.InterfaceKind
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.testing.InterfaceModuleContract
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class PositionSerialModuleTest : InterfaceModuleContract() {
    override val module: InterfaceModule = PositionSerialModule

    @Test
    fun isAPositionSource() = assertEquals(InterfaceKind.POSITION_SOURCE, module.kind)

    @Test
    fun theListHoldsTheShieldAndWhatIsOnUsb() {
        val devices = Files.createTempDirectory("dev").toFile()
        try {
            assertEquals(emptyList(), ports(devices))
            val names = listOf("serial0", "ttyAMA0", "ttyUSB0", "serial/by-id/usb-b-port0", "serial/by-id/usb-a-port0")
            names.forEach { name -> devices.resolve(name).also { it.parentFile.mkdirs() }.writeText("") }
            val expected = listOf("serial0", "serial/by-id/usb-a-port0", "serial/by-id/usb-b-port0")
            assertEquals(expected.map { File(devices, it).path }, ports(devices))
        } finally {
            devices.deleteRecursively()
        }
    }
}
