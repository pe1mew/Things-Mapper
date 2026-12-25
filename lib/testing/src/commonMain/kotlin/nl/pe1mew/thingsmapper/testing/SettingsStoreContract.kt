// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals

/** What holds for the settings on every platform (REQ-F-101). */
public abstract class SettingsStoreContract {
    private val flag = SettingKey.flag("upload.wifiOnly", DetailLevel.BASIC, default = true)
    private val number = SettingKey.number("position.window", DetailLevel.BASIC, default = 10)
    private val text = SettingKey.text("custom.name", DetailLevel.BASIC, default = "none")
    private val choice = SettingKey.choice("log.level", DetailLevel.BASIC, LogLevel.INFO, LogLevel.entries)

    /** Opens the settings again, as after a restart. */
    protected abstract fun open(): SettingsStore

    @Test
    public fun aSettingHasItsDefaultFirst() {
        val settings = open()
        assertEquals(
            listOf(true, 10, "none", LogLevel.INFO),
            listOf(flag, number, text, choice).map {
                settings.observe(it).value
            },
        )
    }

    @Test
    public fun aSettingSurvivesARestart(): TestResult =
        runTest {
            val odd = " a=b\\n\n#c\r\n ü€ "
            open().run {
                set(flag, false)
                set(number, -3)
                set(text, odd)
                set(choice, LogLevel.WARN)
            }
            val settings = open()
            assertEquals(
                listOf(false, -3, odd, LogLevel.WARN),
                listOf(flag, number, text, choice).map {
                    settings.observe(it).value
                },
            )
        }

    @Test
    public fun whoWatchesASettingSeesItChange(): TestResult =
        runTest {
            val settings = open()
            val seen = async { settings.observe(number).first { it == 12 } }
            settings.set(number, 11)
            settings.set(number, 12)
            assertEquals(12, seen.await())
            assertEquals("none", settings.observe(text).value)
        }

    /** One that was written by another version, or by hand. */
    @Test
    public fun aValueThatDoesNotFitCountsAsNotSet(): TestResult =
        runTest {
            open().set(SettingKey.text(number.name, DetailLevel.BASIC, ""), "ten")
            assertEquals(10, open().observe(number).value)
            open().set(flag, false)
            assertEquals("ten", open().observe(SettingKey.text(number.name, DetailLevel.BASIC, "")).value)
        }
}
