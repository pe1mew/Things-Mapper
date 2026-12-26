// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** SCR-11: TC-SO-09. */
@OptIn(ExperimentalTestApi::class)
class AboutTest : MapperOnScreen() {
    private val tall = DpSize(1000.dp, 1500.dp)
    private val root = File("../..")

    private fun file(name: String) = runBlocking { readFile(name) }

    private fun onAbout(
        isKiosk: Boolean = false,
        test: ComposeUiTest.() -> Unit,
    ) = onScreen(isKiosk = isKiosk, size = tall) {
        if (isKiosk) press("Settings") else click("Settings")
        click("About")
        await("id-1")
        test()
    }

    @Test
    fun saysWhatItIsAndUnderWhichLicence() =
        onAbout {
            await("Version 1.0")
            assertTrue(has("Free software under the GNU GPL, version 3") && has("without any warranty"))
            assertTrue(has("JP Meijers"))
            click("Read the licence")
            await("Additional permission under GNU GPL version 3 section 7")
            press("Back")
            await("Version 1.0")
            press("Back")
            await("Show all settings")
        }

    @Test
    fun theLibrariesHaveTheirLicences() =
        onAbout {
            click("Libraries and map data")
            await("Kotlin and kotlinx")
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText("OpenStreetMap"))
            await("ODbL-1.0")
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText("SLF4J"))
            click("SLF4J")
            await("MIT License")
            await("free of charge")
            runOnIdle { back.backCompleted() }
            await("Kotlin and kotlinx")
        }

    @Test
    fun privacySaysWhoGetsWhat() =
        onAbout {
            click("Privacy")
            await("What stays with you")
            assertTrue(has("ttnmapper.org") && has("Your own server") && has("OpenStreetMap") && has("Nothing else"))
            assertFalse(has("Google"))
        }

    @Test
    fun aProblemLeadsToTheReport() =
        onAbout {
            click("Report a problem")
            await("Events")
            await("Include the last raw messages")
        }

    /** It has no browser: a phone reads the address from the screen. */
    @Test
    fun theKioskShowsTheAddressAsACode() =
        onAbout(isKiosk = true) {
            assertFalse(has("Report a problem") || has("Copy"))
            click("Source code")
            await("https://github.com/pe1mew/Things-Mapper")
            awaitNamed("https://github.com/pe1mew/Things-Mapper")
        }

    @Test
    fun theTextsAreThoseOfTheRepository() {
        assertEquals(File(root, "LICENSE").readText(), file("licences/GPL-3.0-only.txt"))
        val quoted =
            File(root, "license.md")
                .readLines()
                .dropWhile { !it.startsWith("> **Additional permission") }
                .takeWhile { it.startsWith(">") }
                .joinToString("\n") { it.removePrefix(">").removePrefix(" ").replace(Regex("[*`]"), "") }
        assertEquals(quoted.trim(), file("licences/additional-permission.txt").trim())
    }

    /** Every text that must go along is in the app: only what has no conditions, or a place of its own, is without. */
    @Test
    fun everyLibraryHasItsText() {
        val libraries = Library.read(file("libraries.txt"))
        val without = libraries.filter { it.page == null }.map { it.name }
        assertEquals(listOf("SQLite", "Google Play services", "OpenJDK", "OpenStreetMap").sorted(), without.sorted())
        for (page in AboutPage.entries) {
            page.licence?.let { assertTrue(paragraphs(file("licences/$it.txt")).size > 2, it) }
        }
        val phone = libraries.filter { it.isOn("ios") }.map { it.name }
        assertTrue("Ktor" in phone && "Skia" in phone && "tomlj" !in phone && "OkHttp" !in phone)
        val ofPhones = listOf("Guava ListenableFuture", "Google Play services", "ZXing Android Embedded")
        assertEquals(ofPhones, libraries.filterNot { it.isOn("linux") }.map { it.name })
        assertTrue(libraries.any { it.name == "OkHttp" && it.isOn("android") })
        val ofPlay = libraries.filter { it.isOn("android", hasPlay = true) && !it.isOn("android") }
        assertEquals(listOf("Google Play services"), ofPlay.map { it.name })
    }

    @Test
    fun aParagraphIsOneLine() = assertEquals(listOf("a b", "c"), paragraphs("\n  a\n  b\n\n\n  c\n"))
}
