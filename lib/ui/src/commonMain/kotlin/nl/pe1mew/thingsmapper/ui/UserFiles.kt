// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.ReportFile

/** The files of the user, which they point out themselves in the dialogs of the platform. */
public interface UserFiles {
    /** Null when the user has chosen none after all. */
    public suspend fun open(): ChosenFile?

    /** Null where the system cannot hand a file to another app. */
    public val sharing: FileSharing? get() = null

    /**
     * Writes the [text] where the user wants it; they are offered this [name]. A text that [isPrivate] nobody else on
     * this computer may read.
     */
    public suspend fun save(
        name: String,
        text: String,
        isPrivate: Boolean,
    ): SaveResult

    /** Packs the [files] into one ZIP file where the user wants it; they are offered this [name]. */
    public suspend fun savePacked(
        name: String,
        files: List<ReportFile>,
    ): SaveResult
}

/** Lets the user choose the app that gets a file. Whether one did is not known; false when it could not be offered. */
public interface FileSharing {
    public suspend fun share(
        name: String,
        text: String,
    ): Boolean

    /** The [files] in one ZIP file. */
    public suspend fun sharePacked(
        name: String,
        files: List<ReportFile>,
    ): Boolean
}

public class ChosenFile(
    public val name: String,
    /** Null when it cannot be read, or is no text of a size that the app has use for. */
    public val text: String?,
)

public enum class SaveResult {
    SAVED,
    CANCELLED,
    FAILED,
}
