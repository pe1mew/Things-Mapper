// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileReading
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.source_code_qr

/** What is on the screen while a profile goes to another copy of the app, or comes from there (FDS-1.5). */
internal sealed interface TransferStep {
    data class Export(
        val profile: Profile,
        val key: KeyChoice,
        val ways: FileWays = FileWays(),
    ) : TransferStep

    data class Code(
        val profile: Profile,
        val key: KeyChoice,
        /** Null until it is made. */
        val picture: CodePicture? = null,
    ) : TransferStep

    /** The content, for the user to judge before it is saved. */
    data class Import(
        val found: ProfileReading.Found,
        /** The name of the file, or that it was a code. */
        val source: Phrase,
        /** Whose certificate it brings. */
        val authority: List<String> = emptyList(),
        val hasCustom: Boolean = false,
        /** The server lets nobody in without one. */
        val needsKey: Boolean = true,
        /** To accept that others can read along (REQ-NF-020). */
        val asksPlain: Boolean = false,
    ) : TransferStep

    data class Refused(
        val reading: ProfileReading,
        val source: String,
    ) : TransferStep

    /** A file or a code. */
    data object Choose : TransferStep

    /** The camera looks for a code; the last one had the [problem]. */
    data class Scan(
        val problem: ProfileReading? = null,
    ) : TransferStep
}

/** Off again for every export (REQ-F-006). */
internal data class KeyChoice(
    /** There is one to include. */
    val exists: Boolean,
    val isIncluded: Boolean = false,
    val isAsked: Boolean = false,
)

/** With [code] null the profile is too large for one. */
internal class CodePicture(
    val code: QrCode?,
)

internal sealed interface TransferEvent {
    data class IncludeKey(
        val isOn: Boolean,
    ) : TransferEvent

    /** The answer to the question of a step. */
    data class Answer(
        val isYes: Boolean,
    ) : TransferEvent

    data class Write(
        val way: FileWay,
    ) : TransferEvent

    /** From a file or, with a camera, from whichever the user chooses. */
    data object Import : TransferEvent

    data object Open : TransferEvent

    data object Scan : TransferEvent

    /** The [text] of a code that the camera sees. */
    data class Read(
        val text: String,
    ) : TransferEvent

    data object Save : TransferEvent

    data object Close : TransferEvent
}

@Stable
internal class ProfileTransfer(
    private val app: Mapper,
    private val system: SystemParts,
    private val scope: CoroutineScope,
    /** With a profile that has just been stored. */
    private val onStored: suspend (Profile) -> Unit,
) {
    /** Null where there are no dialogs to choose a file in. */
    private val files = system.files
    val camera: CodeCamera? = system.camera
    var step: TransferStep? by mutableStateOf(null)
        private set

    fun on(event: TransferEvent) {
        val now = step
        when (event) {
            is TransferEvent.IncludeKey -> {
                now?.key?.let { put(it.copy(isIncluded = false, isAsked = event.isOn)) }
            }

            is TransferEvent.Answer -> {
                answer(event.isYes)
            }

            is TransferEvent.Write -> {
                if (now is TransferStep.Export) scope.launch { write(now, event.way) }
            }

            TransferEvent.Import -> {
                if (camera == null) scope.launch { open() } else step = TransferStep.Choose
            }

            TransferEvent.Open -> {
                scope.launch { open() }
            }

            TransferEvent.Scan -> {
                step = TransferStep.Scan()
            }

            is TransferEvent.Read -> {
                read(event.text)
            }

            TransferEvent.Save -> {
                if (now is TransferStep.Import) save(now)
            }

            TransferEvent.Close -> {
                step = null
            }
        }
    }

    fun export(
        profile: Profile,
        asCode: Boolean,
    ) {
        scope.launch {
            val key = KeyChoice(app.profiles.secretOf(profile) != null)
            val ways = FileWays(canShare = files?.sharing != null)
            step = if (asCode) TransferStep.Code(profile, key) else TransferStep.Export(profile, key, ways)
            draw()
        }
    }

    private val TransferStep.key: KeyChoice?
        get() =
            when (this) {
                is TransferStep.Export -> key
                is TransferStep.Code -> key
                else -> null
            }

    private fun put(key: KeyChoice) {
        when (val now = step) {
            is TransferStep.Export -> {
                step = now.copy(key = key)
            }

            is TransferStep.Code -> {
                val isAnother = key.isIncluded != now.key.isIncluded
                step = now.copy(key = key, picture = now.picture.takeUnless { isAnother })
                if (isAnother) scope.launch { draw() }
            }

            else -> {}
        }
    }

    private suspend fun draw() {
        val now = step as? TransferStep.Code ?: return
        val text = app.profiles.export(now.profile, now.key.isIncluded, isCompact = true)
        val picture = withContext(Dispatchers.Default) { CodePicture(qrCode(text)) }
        val then = step
        // The user may have closed it, or chosen otherwise
        if (then is TransferStep.Code && then.key.isIncluded == now.key.isIncluded) step = then.copy(picture = picture)
    }

    private fun answer(isYes: Boolean) {
        val now = step
        if (now is TransferStep.Import) {
            step = now.copy(asksPlain = false)
            if (isYes) store(now.found.profile.copy(insecureAcknowledged = true), now.found.secret)
        } else {
            now?.key?.let { put(it.copy(isIncluded = isYes, isAsked = false)) }
        }
    }

    private suspend fun write(
        now: TransferStep.Export,
        way: FileWay,
    ) {
        val withKey = now.key.isIncluded
        val text = app.profiles.export(now.profile, withKey)
        val name = fileName(now.profile.name)
        val result =
            when (way) {
                FileWay.SAVE -> files?.save(name, text, isPrivate = withKey)
                FileWay.SHARE -> files?.sharing?.share(name, text)?.let(::resultOf)
            } ?: return
        // The user may have closed the sheet in the meantime
        if (step != now) return
        step =
            when (result) {
                SaveResult.SAVED -> null
                SaveResult.CANCELLED -> now
                SaveResult.FAILED -> now.copy(ways = now.ways.copy(failed = way))
            }
    }

    private suspend fun open() {
        val file = files?.open() ?: return
        val reading = file.text?.let(app.profiles::read) ?: ProfileReading.NoProfile
        step =
            if (reading is ProfileReading.Found) {
                app.judge(reading, Phrase.Verbatim(file.name))
            } else {
                TransferStep.Refused(reading, file.name)
            }
    }

    /** After a code that is no profile the camera goes on (FDS-1.5). */
    private fun read(code: String) {
        if (step !is TransferStep.Scan) return
        val reading = app.profiles.read(code)
        step =
            if (reading is ProfileReading.Found) {
                app.judge(reading, phrase(Res.string.source_code_qr))
            } else {
                TransferStep.Scan(reading)
            }
    }

    private fun save(now: TransferStep.Import) {
        val profile = now.found.profile
        if (profile.tls) store(profile, now.found.secret) else step = now.copy(asksPlain = true)
    }

    private fun store(
        profile: Profile,
        secret: Secret?,
    ) {
        step = null
        scope.launch {
            app.profiles.save(profile, secret ?: Secret(""))
            app.profiles.all
                .first()
                .find { it.id == profile.id }
                ?.let { onStored(it) }
        }
    }
}

private fun Mapper.judge(
    found: ProfileReading.Found,
    source: Phrase,
): TransferStep {
    val authority = found.profile.caCertificate?.let(linking()::subjects)
    val hasCustom = settings.observe(UploadSettings.customEnabled).value
    return TransferStep.Import(found, source, authority.orEmpty(), hasCustom, profiles.needsKey(found.profile))
}

/** Such as `thingsmapper-van-2.json`: a name that every file system takes. */
internal fun fileName(profile: String): String {
    val words = profile.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    return (listOf("thingsmapper") + words).joinToString("-").take(LONGEST_NAME).trimEnd('-') + ".json"
}

private const val LONGEST_NAME = 60
