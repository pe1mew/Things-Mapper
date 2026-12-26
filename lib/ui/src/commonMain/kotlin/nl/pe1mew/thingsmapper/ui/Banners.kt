// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable

/** How long the cross hides a banner (04 GUI design, SCR-13). */
internal enum class Hides {
    /** The cause went away and came back. */
    UNTIL_NEXT_TIME,

    /** A new session has begun. */
    FOR_THE_SESSION,

    /** It has no cross: its button takes the cause away. */
    NEVER,
}

/** In the order in which they show: errors, the link, the position, the uploads, hints. */
internal enum class BannerKind(
    val hides: Hides = Hides.UNTIL_NEXT_TIME,
    val tone: Tone = Tone.WARN,
) {
    SESSION_ENDED(tone = Tone.ERROR),

    /** The provisioning file has mistakes. */
    SETTINGS_FILE(tone = Tone.ERROR),
    LINK_DOWN,
    CERTIFICATE(Hides.FOR_THE_SESSION),

    /** Messages arrive, of another kind of server than the profile says (FDS-3.4). */
    UNREADABLE,
    NO_PACKET,
    NO_POSITION,
    UPLOAD_PAUSED,
    INTERRUPTED(tone = Tone.NEUTRAL),

    /** Without a keyring the secrets stand in a file. */
    PLAIN_SECRETS,

    /** The upload check is overridden in the provisioning file (FDS-10.5). */
    SENDS_FAILING,
    DATABASE_SIZE(tone = Tone.NEUTRAL),

    /** Said once, after the user has refused them (FDS-12.1). */
    NO_NOTIFICATIONS(tone = Tone.NEUTRAL),
    NODE_HINT(Hides.FOR_THE_SESSION, Tone.NEUTRAL),
    POINTS_HIDDEN(Hides.NEVER, Tone.NEUTRAL),
}

/** [about] tells banners of one kind apart, such as two targets that pause or two nodes. */
internal data class BannerKey(
    val kind: BannerKind,
    val about: String = "",
)

@Immutable
internal data class Banner(
    val key: BannerKey,
    val title: Phrase,
    val text: Phrase? = null,
    val buttons: List<BannerButton> = emptyList(),
)

@Immutable
internal data class BannerButton(
    val text: Phrase,
    val event: HomeEvent,
)

/** Which banners show, out of those whose cause is there, and which the user has closed. */
@Immutable
internal data class BannerQueue(
    private val present: List<Banner> = emptyList(),
    private val closed: Set<BannerKey> = emptySet(),
) {
    /** The most important one first. */
    val shown: List<Banner> = present.filter { it.key !in closed }.sortedBy { it.key.kind }

    /** What is there now; a closed banner whose cause has gone may show again the next time. */
    fun with(banners: List<Banner>): BannerQueue {
        val keys = banners.map { it.key }.toSet()
        return BannerQueue(banners, closed.filter { it in keys || it.kind.hides == Hides.FOR_THE_SESSION }.toSet())
    }

    fun without(key: BannerKey): BannerQueue = copy(closed = closed + key)

    /**
     * For the drive view. Whether the map shows points matters on the map only, and nobody edits a profile at the
     * wheel.
     */
    fun atTheWheel(): BannerQueue =
        without(BannerKey(BannerKind.POINTS_HIDDEN)).run {
            copy(
                present =
                    present.map {
                        it.copy(
                            buttons =
                                it.buttons.filter { button ->
                                    button.event !is HomeEvent.Leads
                                },
                        )
                    },
            )
        }

    fun sessionStarted(): BannerQueue = copy(closed = closed.filter { it.kind.hides != Hides.FOR_THE_SESSION }.toSet())
}
