// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val SYNC = 0
private const val ABS = 3
private const val SLOT = 0x2f
private const val X = 0x35
private const val Y = 0x36
private const val ID = 0x39

/** As the kernel reports them; the list of devices is that of a Raspberry Pi 3B with its 7-inch display. */
class TouchScreenTest {
    private val devices =
        """
        I: Bus=0000 Vendor=0000 Product=0000 Version=0000
        N: Name="vc4-hdmi HDMI Jack"
        H: Handlers=event1
        B: PROP=20
        B: EV=21

        I: Bus=0018 Vendor=0000 Product=0000 Version=0000
        N: Name="10-0038 generic ft5x06 (79)"
        H: Handlers=mouse0 event2
        B: PROP=2
        B: EV=b
        B: KEY=400 0 0 0 0 0
        B: ABS=260800000000003

        """.trimIndent()

    private fun events(vararg events: Triple<Int, Int, Int>): ByteArray {
        val bytes = ByteBuffer.allocate(events.size * EVENT_BYTES).order(ByteOrder.nativeOrder())
        events.forEach { (type, code, value) ->
            bytes
                .putLong(1)
                .putLong(2)
                .putShort(type.toShort())
                .putShort(code.toShort())
                .putInt(value)
        }
        return bytes.array()
    }

    private fun fingers(vararg events: Triple<Int, Int, Int>): List<List<Finger>> =
        buildList { TouchEvents().read(ByteBuffer.wrap(events(*events)).order(ByteOrder.nativeOrder())) { add(it) } }

    private val report = Triple(SYNC, 0, 0)

    @Test
    fun theDisplayIsFoundAmongTheDevices() {
        assertEquals("event2", touchDevice(devices))
        assertNull(touchDevice(devices.replace("PROP=2\n", "PROP=1\n")), "a touchpad")
        assertNull(touchDevice(devices.replace("ABS=260800000000003", "ABS=3")), "one finger only")
        assertNull(touchDevice(""))
    }

    @Test
    fun twoFingersAreFollowed() {
        val seen =
            fingers(
                Triple(ABS, ID, 7),
                Triple(ABS, X, 100),
                Triple(ABS, Y, 200),
                report,
                Triple(ABS, SLOT, 1),
                Triple(ABS, ID, 8),
                Triple(ABS, X, 300),
                Triple(ABS, Y, 210),
                report,
                Triple(ABS, X, 310),
                Triple(ABS, SLOT, 0),
                Triple(ABS, Y, 190),
                report,
                Triple(ABS, ID, -1),
                report,
                Triple(ABS, SLOT, 1),
                Triple(ABS, ID, -1),
                report,
            )
        val expected =
            listOf(
                listOf(Finger(7, 100f, 200f)),
                listOf(Finger(7, 100f, 200f), Finger(8, 300f, 210f)),
                listOf(Finger(7, 100f, 190f), Finger(8, 310f, 210f)),
                listOf(Finger(8, 310f, 210f)),
                emptyList(),
            )
        assertEquals(expected, seen)
    }

    /** The kernel reports only what differs from the finger before it in the same slot. */
    @Test
    fun aFingerAtTheHeightOfTheOneBeforeItIsSeen() {
        val seen =
            fingers(
                Triple(ABS, ID, 7),
                Triple(ABS, X, 100),
                Triple(ABS, Y, 200),
                report,
                Triple(ABS, ID, -1),
                report,
                Triple(ABS, ID, 8),
                Triple(ABS, X, 300),
                report,
                Triple(ABS, ID, -1),
                report,
                Triple(ABS, ID, 9),
                report,
            )
        val expected = listOf(Finger(7, 100f, 200f), null, Finger(8, 300f, 200f), null, Finger(9, 300f, 200f))
        assertEquals(expected, seen.map { it.singleOrNull() })
    }

    @Test
    fun afterLostEventsNoFingerIsLeftBehind() {
        val lost =
            fingers(
                Triple(ABS, ID, 7),
                Triple(ABS, X, 100),
                Triple(ABS, Y, 200),
                report,
                Triple(SYNC, 3, 0),
                report,
                Triple(ABS, X, 120),
                report,
            )
        assertEquals(listOf(1, 0, 0), lost.map { it.size })
    }

    @Test
    fun withoutADisplayThereAreNoFingers() =
        runBlocking {
            assertEquals(emptyList(), TouchScreen { null }.fingers().toList())
            val broken =
                object : InputStream() {
                    override fun read() = throw IOException("gone")
                }
            assertEquals(emptyList(), TouchScreen { broken }.fingers().toList())
        }

    @Test
    fun theFingersOfTheDisplayComeThrough() =
        runBlocking {
            val bytes = events(Triple(ABS, ID, 7), Triple(ABS, X, 5), Triple(ABS, Y, 6), report)
            assertEquals(listOf(Finger(7, 5f, 6f)), TouchScreen { ByteArrayInputStream(bytes) }.fingers().first())
        }
}
