// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import com.fazecast.jSerialComm.SerialPort
import com.fazecast.jSerialComm.SerialPortInvalidPortException
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.SourceProblem
import java.io.File

private const val DATA_BITS = 8

/** So long a read waits for bytes; the source stops within this time. */
private const val WAIT_MS = 200

/** What the system says when another program has the lock: Linux, macOS, and a port that is busy. */
private val taken = setOf(11, 35, 16)

/**
 * Opens the port for reading, with its lock (document 13 §2). The object of the library is new each time: a receiver
 * that is plugged in again has the same lasting name but may be another device behind it.
 */
internal fun openPort(port: ReceiverPort): Opened {
    val file = File(port.path)
    val serial = if (file.exists()) serialPort(port) else null
    return when {
        serial == null -> Opened.Refused(SourceProblem.NOT_CONNECTED)
        !file.canRead() || !file.canWrite() -> Opened.Refused(SourceProblem.NO_PERMISSION)
        serial.openPort(0) -> Opened.Port(OpenPort(serial, file))
        serial.lastErrorCode in taken -> Opened.Refused(SourceProblem.IN_USE)
        else -> Opened.Refused(SourceProblem.NOT_CONNECTED)
    }
}

/** Null when the port has gone in the meantime. */
private fun serialPort(port: ReceiverPort): SerialPort? =
    try {
        SerialPort.getCommPort(port.path).apply {
            setComPortParameters(port.baud, DATA_BITS, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY)
            setFlowControl(SerialPort.FLOW_CONTROL_DISABLED)
            setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, WAIT_MS, 0)
        }
    } catch (_: SerialPortInvalidPortException) {
        null
    }

private class OpenPort(
    private val serial: SerialPort,
    private val file: File,
) : SerialInput {
    override suspend fun read(buffer: ByteArray): Int {
        val count = serial.readBytes(buffer, buffer.size)
        // Not every driver reports an error when a receiver is pulled out, but its name disappears
        return if (count == 0 && !file.exists()) -1 else count
    }

    override fun close() {
        val isClosed = serial.closePort()
        check(isClosed) { "the port $file does not close" }
    }
}
