// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LastPacket
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.NodeHint
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SessionAlerts
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadStatus

/** What the primary control does now. */
internal enum class Control {
    START,
    STOP,

    /** *Stop* is at work. */
    BUSY,
}

/** What the map and the drive view share, and the bar on the other screens. */
@Immutable
internal data class HomeState(
    val indicators: List<Indicator> = emptyList(),
    val control: Control = Control.START,
    val session: SessionLine? = null,
    /** Has to be done before a session can start. */
    val missing: StartProblem? = null,
    val banners: BannerQueue = BannerQueue(),
    val live: LiveView = LiveView(),
    val ended: EndedSession? = null,
    /** The active one. */
    val profile: Profile? = null,
    /** The steps of the first start are done, and nothing was mapped yet. */
    val isReady: Boolean = false,
    /** Such as "Things Mapper 1.0.0". */
    val version: String = "",
)

internal sealed interface HomeEvent {
    data object Start : HomeEvent

    data object Stop : HomeEvent

    data object ShowPoints : HomeEvent

    /** *Retry now* of a target that is paused. */
    data class RetryNow(
        val target: TargetId,
    ) : HomeEvent

    /** The node takes the position of the app again. */
    data class UndoMode(
        val hint: NodeHint.SendsPosition,
    ) : HomeEvent

    data object UploadAgain : HomeEvent

    data object CloseSummary : HomeEvent

    /** The steps of the first start have ended; no longer so once the card that says it is closed. */
    data class Introduced(
        val isIt: Boolean,
    ) : HomeEvent

    /** To the editor of the active profile, a page of the settings, the diagnostics or the help on nodes. */
    sealed interface Leads : HomeEvent

    data object EditProfile : Leads

    data class OpenSettings(
        val page: SettingsPage,
    ) : Leads

    data object ShowHelp : Leads

    data class ShowDetails(
        val filter: EventFilter,
    ) : Leads

    /** *Allow location*: to the step that asks the phone for it. */
    data object AllowLocation : Leads

    /** The user has refused them, and the session goes on without. */
    data object HasNoNotifications : HomeEvent

    data class Close(
        val banner: BannerKey,
    ) : HomeEvent
}

/** The session, or the one that has just ended with an error. */
internal class RunView(
    val state: SessionState,
    val links: Collection<LinkState>,
    val last: LastPacket?,
    val summary: SessionSummary?,
) {
    /** Of a session that ended with an error and still shows. */
    val endedAt: EpochNanos?
        get() = if (state is SessionState.Error) summary?.session?.endedAt else null

    /** Refused since the start of the session. */
    val rejected: Map<TargetId, Int>
        get() = summary?.uploads.orEmpty().mapValues { (_, counts) -> counts[OutboxState.REJECTED]?.toInt() ?: 0 }
}

internal class Surroundings(
    val profile: Profile?,
    /** Null while every node of the profile sends its own. */
    val position: PositionState?,
    val uploads: Map<TargetId, UploadStatus>,
    val hidesPoints: Boolean,
    val notices: Notices,
)

/** What the app has to say besides the indicators. */
internal class Notices(
    val alerts: SessionAlerts,
    val hints: List<NodeHint>,
    val ended: EndedSession?,
)

internal val SessionState.session: Session?
    get() =
        when (this) {
            is SessionState.Idle -> null
            is SessionState.Starting -> session
            is SessionState.Running -> session
            is SessionState.Stopping -> session
            is SessionState.Error -> session
        }

internal val SessionState.control: Control
    get() =
        when (this) {
            is SessionState.Idle, is SessionState.Error -> Control.START
            is SessionState.Starting, is SessionState.Running -> Control.STOP
            is SessionState.Stopping -> Control.BUSY
        }

/** What the user can see to be missing, or else what the last *Start* was [refused] for. */
internal fun missing(
    state: SessionState,
    profile: Profile?,
    refused: StartProblem?,
): StartProblem? =
    when {
        state.control != Control.START -> null

        profile == null -> StartProblem.NO_PROFILE

        !profile.hasNode -> StartProblem.NO_NODE

        // Has been solved since
        refused == StartProblem.NO_PROFILE || refused == StartProblem.NO_NODE -> null

        else -> refused
    }

/** What a node said of its position in this measurement (FDS-4.6). */
internal fun Measurement.nodePosition(): NodePosition? {
    val position = position?.takeIf { it.method == PositionMethod.NODE }
    return if (position == null) {
        noPositionReason?.let(NodePosition::Missing)
    } else {
        NodePosition.Found(position.lat, position.lon, satellites = position.satellites)
    }
}
