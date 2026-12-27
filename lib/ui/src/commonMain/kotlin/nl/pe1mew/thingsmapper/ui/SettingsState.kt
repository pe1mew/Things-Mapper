// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadChange

/** A kind of receiver of this build, with the ports it could be on now. */
@Immutable
internal data class SourceOffer(
    val id: String,
    val label: PositionLabel,
    val ports: List<String> = emptyList(),
    /** Whether it can tell about where the user is while it searches. */
    val canApproximate: Boolean = false,
)

/** What the chosen source brings, at the moment [now] on its own time scale. */
@Immutable
internal data class PositionStatus(
    val position: PositionState,
    val now: EpochNanos,
)

/** What the app is asked before it does something that costs data, measurements or safety. */
@Immutable
internal class SettingsQuestion(
    val kind: Kind,
    /** Measurements that will not be sent. */
    val count: Int = 0,
    val onConfirm: suspend () -> Unit,
) {
    enum class Kind { SWITCH_OFF, CHANGE_FORMAT, SEND_FAILING, NOT_ENCRYPTED, DISCARD, CLEAR_TILES }
}

/** What the pages show beside the values of the settings. */
@Immutable
internal data class SettingsFacts(
    val profile: String? = null,
    val installation: String = "",
    /** Such as `1.0.0`. */
    val version: String = "",
    /** The targets of this build (REQ-C-014). */
    val targets: Set<TargetId> = emptySet(),
    /** What the receivers of this build bring, by the id of their module (REQ-C-003). */
    val sources: Map<String, PositionLabel> = emptyMap(),
    val canApproximate: Boolean = false,
    /** The name of the custom endpoint; null while there is none. */
    val server: String? = null,
    val isServerFixed: Boolean = false,
    val offers: List<SourceOffer> = emptyList(),
    /** Whether the device can sound for a packet, and vibrate for it. */
    val canSound: Boolean = false,
    val canVibrate: Boolean = false,
    /** Null while no page needs the position. */
    val position: PositionStatus? = null,
    /** In bytes; null until they are counted. */
    val tiles: Long? = null,
    /** The room for tiles that this kind of computer has without a choice of the user, in MB. */
    val usualCache: Int = 0,
)

@Immutable
internal data class SettingsState(
    val page: SettingsPage = SettingsPage.OVERVIEW,
    val values: SettingValues = SettingValues(),
    val facts: SettingsFacts = SettingsFacts(),
    /** What the user fills in on this [page]. */
    val form: PageForm? = null,
    val question: SettingsQuestion? = null,
)

internal sealed interface SettingsEvent {
    data class Open(
        val page: SettingsPage,
    ) : SettingsEvent

    data object Back : SettingsEvent

    data class Change<T>(
        val key: SettingKey<T>,
        val value: T,
    ) : SettingsEvent

    /** One that has a meaning for what waits in the queue. */
    data class Upload(
        val change: UploadChange,
    ) : SettingsEvent

    /** The id of a module, or [ReceiverSettings.MANUAL]. */
    data class ChooseSource(
        val id: String,
    ) : SettingsEvent

    /** What is filled in on the page. */
    data object Save : SettingsEvent

    data object ClearTiles : SettingsEvent

    data object Confirm : SettingsEvent

    data object Cancel : SettingsEvent
}
