// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.ReportFile
import nl.pe1mew.thingsmapper.ui.ChosenFile
import nl.pe1mew.thingsmapper.ui.FileSharing
import nl.pe1mew.thingsmapper.ui.SaveResult
import nl.pe1mew.thingsmapper.ui.UserFiles
import nl.pe1mew.thingsmapper.ui.packed
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException

/** The files that the user points out in the window of Android; the app sees no others and needs no permission. */
internal class PhoneFiles(
    private val content: ContentResolver,
    private val questions: Questions,
    override val sharing: FileSharing,
) : UserFiles {
    override suspend fun open(): ChosenFile? {
        val file = questions.open.ask(arrayOf("*/*")) ?: return null
        return withContext(Dispatchers.IO) { ChosenFile(nameOf(file), read(file)) }
    }

    private fun nameOf(file: Uri): String =
        content
            .query(file, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            .orEmpty()

    private fun read(file: Uri): String? =
        try {
            // Strict: what is no text at all is refused
            content
                .openInputStream(file)
                ?.use { it.readUpTo(MOST_BYTES + 1) }
                ?.takeIf { it.limit() <= MOST_BYTES }
                ?.let { "${Charsets.UTF_8.newDecoder().decode(it)}" }
        } catch (_: CharacterCodingException) {
            null
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    private fun InputStream.readUpTo(most: Int): ByteBuffer {
        val bytes = ByteArray(most)
        var count = 0
        do {
            val more = read(bytes, count, most - count)
            count += more.coerceAtLeast(0)
        } while (more > 0)
        return ByteBuffer.wrap(bytes, 0, count)
    }

    /** Who can read the file is up to the place that the user has chosen. */
    override suspend fun save(
        name: String,
        text: String,
        isPrivate: Boolean,
    ): SaveResult = write(name) { text.encodeToByteArray() }

    override suspend fun savePacked(
        name: String,
        files: List<ReportFile>,
    ): SaveResult = write(name) { files.packed() }

    private suspend fun write(
        name: String,
        bytes: () -> ByteArray,
    ): SaveResult {
        val file = questions.save.ask(name) ?: return SaveResult.CANCELLED
        return withContext(Dispatchers.IO) {
            try {
                // An older and longer content would otherwise stay behind the new one
                val output = content.openOutputStream(file, "wt")
                output?.use { it.write(bytes()) }
                if (output == null) SaveResult.FAILED else SaveResult.SAVED
            } catch (_: IOException) {
                SaveResult.FAILED
            } catch (_: SecurityException) {
                SaveResult.FAILED
            }
        }
    }

    private companion object {
        /** A profile takes a few kilobytes, a list of certificates some hundreds. */
        const val MOST_BYTES = 500_000
    }
}
