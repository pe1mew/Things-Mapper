// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the package tells Android about itself. */
class ManifestTest {
    /** All that Android knows. */
    private val domains =
        listOf("root", "file", "database", "sharedpref", "external") +
            listOf("device_root", "device_file", "device_database", "device_sharedpref")

    /** As it stands in the package, with what the libraries add. */
    private val manifest = read(checkNotNull(System.getProperty("mergedManifest")))

    private fun read(name: String): Element =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(File(name))
            .documentElement

    private val Element.children get() =
        (0..<childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

    private fun assertLeavesOutAll(rules: Element) {
        assertEquals(setOf("exclude"), rules.children.map { it.tagName }.toSet())
        assertEquals(setOf("."), rules.children.map { it.getAttribute("path") }.toSet())
        assertEquals(domains.sorted(), rules.children.map { it.getAttribute("domain") }.sorted())
    }

    /** Nothing goes to another phone or to a cloud by itself, the installation id least of all (TC-UP-13). */
    @Test
    fun aPhoneWithAndroid12OrLaterTakesNothingAlong() {
        val rules = read("src/main/res/xml/data_extraction_rules.xml").children
        assertEquals(listOf("cloud-backup", "device-transfer"), rules.map { it.tagName })
        rules.forEach(::assertLeavesOutAll)
    }

    @Test
    fun anOlderPhoneTakesNothingAlong() = assertLeavesOutAll(read("src/main/res/xml/full_backup_content.xml"))

    @Test
    fun theApplicationUsesTheRules() {
        val application = manifest.children.single { it.tagName == "application" }
        assertEquals("false", application.getAttribute("android:allowBackup"))
        assertEquals("@xml/data_extraction_rules", application.getAttribute("android:dataExtractionRules"))
        assertEquals("@xml/full_backup_content", application.getAttribute("android:fullBackupContent"))
    }

    /** TC-DS-05. The last one is of a library: only the app itself has it, and it is asked of nobody. */
    @Test
    fun asksForNothingButThis() {
        val asked = manifest.children.filter { it.tagName.startsWith("uses-permission") }
        val expected =
            listOf(
                "ACCESS_COARSE_LOCATION",
                "ACCESS_FINE_LOCATION",
                "ACCESS_NETWORK_STATE",
                "CAMERA",
                "CHANGE_NETWORK_STATE",
                "FOREGROUND_SERVICE",
                "FOREGROUND_SERVICE_CONNECTED_DEVICE",
                "FOREGROUND_SERVICE_LOCATION",
                "INTERNET",
                "POST_NOTIFICATIONS",
                "VIBRATE",
                "WAKE_LOCK",
            ).map { "android.permission.$it" } +
                "nl.pe1mew.thingsmapper.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        assertEquals(expected, asked.map { it.getAttribute("android:name") }.sorted())
    }

    /** A device without a camera, without GPS or without a phone in it can have the app too (FDS-1.5). */
    @Test
    fun needsNoPartOfThePhone() {
        val parts = manifest.children.filter { it.tagName == "uses-feature" }
        val needed = parts.filter { it.getAttribute("android:required") != "false" }
        // Of the library for the camera: any version of OpenGL is enough, and every Android has one
        assertEquals(emptyList(), needed.map { it.getAttribute("android:name") })
    }

    /** Of the database, the settings and the keys no other app can ever get a file. */
    @Test
    fun onlyTheFolderForSharingCanBeShared() {
        val places = read("src/main/res/xml/shared_files.xml").children
        assertEquals(listOf("cache-path" to "shared/"), places.map { it.tagName to it.getAttribute("path") })
    }

    /** Other apps can open the window, and nothing else. */
    @Test
    fun onlyTheWindowIsOpenToOthers() {
        val parts = manifest.children.single { it.tagName == "application" }.children
        val open = parts.filter { it.getAttribute("android:exported") == "true" }
        val free = open.filter { it.getAttribute("android:permission").isEmpty() }
        assertEquals(
            listOf("nl.pe1mew.thingsmapper.android.MainActivity"),
            free.map { it.getAttribute("android:name") },
        )
        assertEquals(
            setOf("", "android.permission.DUMP"),
            open.map { it.getAttribute("android:permission") }.toSet(),
        )
    }
}
