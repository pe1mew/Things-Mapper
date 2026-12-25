// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import nl.pe1mew.thingsmapper.core.Secret
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.exists
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText

/** Reads what the file refers to: secrets from a file or the environment, and certificates (FDS §3.7). */
internal class SecretFiles(
    private val folder: Path,
    private val environment: (String) -> String?,
    private val user: String = System.getProperty("user.name"),
) {
    /** The secret of [name]`_file` or [name]`_env`; null when there is none, or it is refused, which is reported. */
    fun secret(
        section: Section,
        name: String,
    ): Secret? {
        val file = section.text("${name}_file")
        val variable = section.text("${name}_env")
        return when {
            file != null && variable != null -> {
                null.also { section.report(ProblemKind.TWICE, "${name}_env") }
            }

            file != null -> {
                val refusal = refusal(folder.resolve(file))
                refusal?.let { (kind, detail) -> section.report(kind, "${name}_file", detail) }
                if (refusal == null) read(section, "${name}_file", file) else null
            }

            variable != null -> {
                environment(variable)?.takeIf { it.isNotEmpty() }
                    ?: null.also { section.report(ProblemKind.SECRET_MISSING, "${name}_env", variable) }
            }

            else -> {
                null
            }
        }?.let(::Secret)
    }

    /** The text of a file that holds no secret. */
    fun text(
        section: Section,
        key: String,
    ): String? = section.text(key)?.let { read(section, key, it) }

    private fun read(
        section: Section,
        key: String,
        file: String,
    ): String? =
        try {
            // An editor ends the file with a line break
            folder
                .resolve(file)
                .readText()
                .trimEnd('\n', '\r')
                .ifEmpty { null }
                ?: null.also { section.report(ProblemKind.WRONG_VALUE, key, "$file is empty") }
        } catch (e: IOException) {
            null.also { section.report(ProblemKind.UNREADABLE, key, "$e") }
        }

    /** Why a secret is not read from [file]: only its user may be able to, and nobody else may own it. */
    private fun refusal(file: Path): Pair<ProblemKind, String>? {
        if (!file.exists()) return ProblemKind.SECRET_MISSING to "$file"
        val owner = Files.getOwner(file).name
        val rights = file.getPosixFilePermissions()
        val isPrivate = rights.none { it in ofOthers }
        val mode = PosixFilePermissions.toString(rights)
        val expected = "a file of $user with rw------- or r--------"
        return if (file.isRegularFile() && owner == user && isPrivate) {
            null
        } else {
            ProblemKind.SECRET_REFUSED to "$file belongs to $owner with $mode, expected is $expected"
        }
    }

    private companion object {
        val ofOthers = PosixFilePermission.entries.filterNot { it.name.startsWith("OWNER") }.toSet()
    }
}
