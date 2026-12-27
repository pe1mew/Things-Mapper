// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.ReportFile
import nl.pe1mew.thingsmapper.ui.FileSharing
import nl.pe1mew.thingsmapper.ui.packed
import java.io.File
import java.io.IOException

/** The share sheet of Android: the app that the user chooses there may read this one file, and nothing else. */
internal class PhoneSharing(
    private val context: Context,
    private val questions: Questions,
    /** Lasts as long as the process. */
    private val scope: CoroutineScope,
) : FileSharing {
    private val files = SharedFiles(context.cacheDir.resolve("shared"))

    init {
        scope.launch(Dispatchers.IO) { files.tidy() }
    }

    override suspend fun share(
        name: String,
        text: String,
    ): Boolean = share(name, "application/json") { text.encodeToByteArray() }

    override suspend fun sharePacked(
        name: String,
        files: List<ReportFile>,
    ): Boolean = share(name, "application/zip") { files.packed() }

    private suspend fun share(
        name: String,
        type: String,
        bytes: () -> ByteArray,
    ): Boolean {
        val file =
            withContext(Dispatchers.IO) {
                try {
                    files.put(name, bytes())
                } catch (_: IOException) {
                    null
                }
            }
        scope.launch(Dispatchers.IO) {
            delay(SharedFiles.KEPT)
            files.tidy()
        }
        return file != null && withContext(Dispatchers.Main) { offer(file, type) }
    }

    private fun offer(
        file: File,
        type: String,
    ): Boolean {
        val address = FileProvider.getUriForFile(context, "${context.packageName}.shared", file)
        val send =
            Intent(Intent.ACTION_SEND)
                .setType(type)
                .putExtra(Intent.EXTRA_STREAM, address)
                .putExtra(Intent.EXTRA_SUBJECT, file.name)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // The sheet itself may read it too, for the name
        send.clipData = ClipData.newRawUri(file.name, address)
        return questions.withActivity { it.startActivity(Intent.createChooser(send, null)) } != null
    }
}
