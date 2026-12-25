// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.port_shield
import nl.pe1mew.thingsmapper.ui.resources.port_usb

/** Such as "Shield (GPIO)" and "USB: u-blox 7 GPS"; any other port by its path. */
internal fun portName(path: String): Phrase {
    val usb = path.substringAfter(BY_ID, "")
    return when {
        path == SHIELD -> phrase(Res.string.port_shield)
        usb.isEmpty() -> Phrase.Verbatim(path)
        else -> phrase(Res.string.port_usb, Phrase.Verbatim(usb.replace(interfaceOf, "").replace('_', ' ')))
    }
}

private const val SHIELD = "/dev/serial0"
private const val BY_ID = "/dev/serial/by-id/usb-"

/** Which of the parts of a USB plug it is: of no use to the user. */
private val interfaceOf = Regex("-if\\d+(-port\\d+)?$")
