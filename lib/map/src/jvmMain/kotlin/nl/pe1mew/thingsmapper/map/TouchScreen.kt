// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

private const val DEVICES = "/proc/bus/input/devices"

/**
 * The fingers on the touch display of a Linux computer, read from the kernel, because a window of Compose for desktop
 * gets one finger only, as a mouse. For a display that reports its own pixels, as the 7-inch display of the Raspberry
 * Pi does, not turned. The user has to be in the group `input`; otherwise, and without such a display, no fingers come.
 */
public class TouchScreen internal constructor(
    private val open: () -> InputStream?,
) {
    public constructor() : this({ File(DEVICES).takeIf { it.canRead() }?.let { openTouchDevice(it.readText()) } })

    /** All fingers on the display, after each change; for [MapState.touched]. */
    public fun fingers(): Flow<List<Finger>> =
        callbackFlow {
            val input = open()
            // A read cannot be interrupted, so the thread may stay until the next touch
            thread(name = "touch display", isDaemon = true) {
                try {
                    input?.let { read(it) { fingers -> trySend(fingers) } }
                } catch (_: IOException) {
                    // The display is gone, or nobody wants to know any more
                } finally {
                    close()
                }
            }
            awaitClose { input?.close() }
        }.conflate()

    private fun read(
        input: InputStream,
        found: (List<Finger>) -> Unit,
    ) {
        val touches = TouchEvents()
        val buffer = ByteArray(EVENT_BYTES * EVENTS_AT_ONCE)
        while (true) {
            val size = input.read(buffer)
            if (size < 0) return
            touches.read(ByteBuffer.wrap(buffer, 0, size).order(ByteOrder.nativeOrder()), found)
        }
    }
}

private fun openTouchDevice(devices: String): InputStream? =
    touchDevice(devices)?.let { File("/dev/input/$it") }?.takeIf { it.canRead() }?.inputStream()

/** The first display that tells several fingers apart, such as `event2`, from the list of the kernel. */
internal fun touchDevice(devices: String): String? =
    devices
        .split("\n\n")
        .firstOrNull { it.bits("PROP").has(DIRECT) && it.bits("ABS").has(SLOT, FINGER_ID, X, Y) }
        ?.let { Regex("event\\d+").find(it)?.value }

private const val HEX = 16

/** The lowest 64 bits; the kernel writes the words from high to low. */
private fun String.bits(name: String): ULong =
    Regex("$name=([0-9a-f ]+)").find(this)?.let {
        it.groupValues[1]
            .trim()
            .substringAfterLast(' ')
            .toULong(HEX)
    } ?: 0u

private fun ULong.has(vararg bits: Int) = bits.all { this shr it and 1u == 1uL }

// From linux/input-event-codes.h
private const val DIRECT = 1
private const val SYNC: Short = 0
private const val ABSOLUTE: Short = 3
private const val REPORT = 0
private const val DROPPED = 3
private const val SLOT = 0x2f
private const val X = 0x35
private const val Y = 0x36
private const val FINGER_ID = 0x39

/** On a computer with 64 bits: time (16), type (2), code (2) and value (4). */
internal const val EVENT_BYTES = 24
private const val TIME_BYTES = 16
private const val EVENTS_AT_ONCE = 64

/** Follows the fingers through the events of the kernel (multi-touch protocol B). */
internal class TouchEvents {
    /** Keeps its place after the finger is lifted: the kernel leaves out what is the same for the next one. */
    private class Slot {
        var id = -1
        var x = Float.NaN
        var y = Float.NaN
    }

    private val slots = sortedMapOf<Int, Slot>()
    private var slot = 0

    fun read(
        events: ByteBuffer,
        found: (List<Finger>) -> Unit,
    ) {
        while (events.remaining() >= EVENT_BYTES) {
            events.position(events.position() + TIME_BYTES)
            val type = events.short
            val code = events.short.toInt()
            val value = events.int
            if (type == ABSOLUTE) change(code, value)
            // Events were lost: what is on the display now is only known again after the next touch
            if (type == SYNC && code == DROPPED) slots.clear()
            if (type == SYNC && code == REPORT) found(fingers())
        }
    }

    private fun change(
        code: Int,
        value: Int,
    ) {
        if (code == SLOT) slot = value
        val touched = slots.getOrPut(slot) { Slot() }
        when (code) {
            FINGER_ID -> touched.id = value
            X -> touched.x = value.toFloat()
            Y -> touched.y = value.toFloat()
        }
    }

    private fun fingers() =
        slots.values
            .filter { it.id >= 0 && !it.x.isNaN() && !it.y.isNaN() }
            .map { Finger(it.id, it.x, it.y) }
}
