// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Under which an event stands in the diagnostics. */
public enum class EventKind {
    /** The start of the app: its files, its installation id. */
    APP,
    SESSION,
    LINK,
    POSITION,
    UPLOAD,
    PARSE_ERROR,
    QUEUE,
}

/**
 * What can happen. The log and the database keep it in these [words], so that a bug report reads the same everywhere;
 * the screen says it in the language of the user.
 */
public enum class EventType(
    public val kind: EventKind,
    internal val words: String,
) {
    SETTINGS_FILE(EventKind.APP, "Settings file"),
    ID_RENEWED(EventKind.APP, "INSTALLATION_ID_RENEWED"),

    /** This computer has nothing to tell a copy of the app's files by (TDS-5.5). */
    ID_NOT_GUARDED(EventKind.APP, "This computer has no machine id"),
    INTERRUPTED(EventKind.SESSION, "Interrupted"),
    NOT_STARTED(EventKind.SESSION, "Not started"),
    SESSION_FAILED(EventKind.SESSION, "Ended with an error"),
    CONNECTING(EventKind.LINK, "Connecting"),
    SUBSCRIBING(EventKind.LINK, "Subscribing"),
    CONNECTED(EventKind.LINK, "Connected"),
    LINK_RETRY(EventKind.LINK, "Tries again"),
    LINK_FAILED(EventKind.LINK, "Failed"),
    SEARCHING(EventKind.POSITION, "Searching"),
    FIX(EventKind.POSITION, "Fix from"),
    FIX_EXPIRED(EventKind.POSITION, "Fix expired"),
    NO_SOURCE(EventKind.POSITION, "No source"),
    UPLOAD_PAUSED(EventKind.UPLOAD, "Paused"),
    UPLOAD_RESUMED(EventKind.UPLOAD, "Goes on"),
    UPLOAD_REJECTED(EventKind.UPLOAD, "Rejected"),
    UNREADABLE(EventKind.PARSE_ERROR, "Not readable"),

    /** Values that a network server writes in a way the app cannot read (FDS-3.2). */
    LEFT_OUT(EventKind.PARSE_ERROR, "Left out"),
    DROPPED(EventKind.QUEUE, "Messages dropped"),
}

public data class DiagnosticsEvent(
    val at: EpochNanos,
    val kind: EventKind,
    /** The words of its type, and then what it is about. */
    val message: String,
) {
    /** Null for an event of another version of the app. */
    public val type: EventType?
        get() = EventType.entries.find { it.kind == kind && message.split(MARK, limit = 2).first() == it.words }

    /** What it is about, for engineers and therefore not translated; null when the type says it all. */
    public val detail: String?
        get() = if (type == null) message else message.substringAfter(MARK, "").ifEmpty { null }

    public companion object {
        private const val MARK = ": "

        /** What is kept of it. */
        public fun message(
            type: EventType,
            detail: String?,
        ): String = type.words + detail?.let { MARK + it }.orEmpty()
    }
}
