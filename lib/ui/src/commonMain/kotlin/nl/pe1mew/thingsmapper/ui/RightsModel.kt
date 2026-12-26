// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.ReceiverSettings

/** What is missing, in the order in which it is asked. */
internal enum class RightsNeed {
    LOCATION,

    /** Switched off in the phone. */
    LOCATION_SWITCH,
    NOTIFICATIONS,
}

/** The step that explains what the phone is going to ask (FDS-12.1). */
@Immutable
internal data class RightsState(
    /** Null while the step does not show. */
    val need: RightsNeed? = null,
    val location: LocationRight = LocationRight.OPEN,
    /** The question after this one is about the notifications. */
    val asksNotifications: Boolean = false,
)

internal sealed interface RightsEvent {
    /** *Start*, which goes on by itself once nothing is missing any more. */
    data object Start : RightsEvent

    /** *Allow location* of a banner. */
    data object Show : RightsEvent

    /** The button of the step. */
    data object Allow : RightsEvent

    data object GoWithout : RightsEvent
}

/** Null for [phone] is a computer, which asks nothing. */
internal class RightsModel(
    private val app: Mapper,
    private val phone: PhoneRights?,
    private val tell: (HomeEvent) -> Unit,
) : ScreenModel<RightsState, RightsEvent>() {
    private val mutableState = MutableStateFlow(RightsState())
    private var startsAfter = false

    /** For whoever has opened the step to go on after it. */
    private var onEnd: () -> Unit = {}
    private var isAsking = false

    override val state: StateFlow<RightsState> = mutableState.asStateFlow()

    init {
        // Back from the settings of the phone
        phone?.let { viewModelScope.launch { it.rights.collect { if (state.value.need != null && !isAsking) look() } } }
    }

    override fun on(event: RightsEvent) {
        viewModelScope.launch {
            when (event) {
                RightsEvent.Start, RightsEvent.Show -> {
                    startsAfter = event == RightsEvent.Start
                    look()
                }

                RightsEvent.Allow -> {
                    allow()
                }

                RightsEvent.GoWithout -> {
                    goWithout()
                }
            }
        }
    }

    /** As a step of the first start; [onEnd] is called at once when nothing is missing. */
    fun introduce(onEnd: () -> Unit) {
        this.onEnd = onEnd
        on(RightsEvent.Show)
    }

    /** Without going on. */
    fun leave() {
        onEnd = {}
        close()
    }

    /** Shows what is missing, or goes on when nothing is. */
    private suspend fun look() {
        val need = need()
        if (need == null) {
            close()
            if (startsAfter) tell(HomeEvent.Start)
        } else {
            val rights = checkNotNull(phone).rights.value
            mutableState.value = RightsState(need, rights.location, asksNotifications(rights))
        }
    }

    private suspend fun need(): RightsNeed? {
        val rights = phone?.rights?.value ?: return null
        val profile = app.activeProfile.first()
        // Without a node the start says what comes first
        val starts = profile?.hasNode == true || !startsAfter
        val isFixed = app.settings.observe(ReceiverSettings.source).value == ReceiverSettings.MANUAL
        val usesLocation = profile?.usesAppPosition != false && !isFixed
        return when {
            !starts -> null
            usesLocation && rights.location != LocationRight.PRECISE -> RightsNeed.LOCATION
            usesLocation && !rights.isLocationOn -> RightsNeed.LOCATION_SWITCH
            asksNotifications(rights) -> RightsNeed.NOTIFICATIONS
            else -> null
        }
    }

    private fun asksNotifications(rights: Rights) =
        rights.canAskNotifications && !app.settings.observe(AppSettings.askedNotifications).value

    /** The windows of the phone come one after the other, without another press (FDS-12.1). */
    private suspend fun allow() {
        val phone = phone ?: return
        isAsking = true
        try {
            when (state.value.need) {
                RightsNeed.LOCATION -> {
                    if (state.value.location == LocationRight.BLOCKED) {
                        phone.openAppSettings()
                    } else {
                        phone.askLocation()
                    }
                }

                RightsNeed.LOCATION_SWITCH -> {
                    phone.openLocationSettings()
                }

                RightsNeed.NOTIFICATIONS, null -> {}
            }
            if (need() == RightsNeed.NOTIFICATIONS) answered(phone.askNotifications())
        } finally {
            isAsking = false
        }
        look()
    }

    private suspend fun answered(isAllowed: Boolean) {
        app.settings.set(AppSettings.askedNotifications, true)
        if (!isAllowed) tell(HomeEvent.HasNoNotifications)
    }

    private suspend fun goWithout() {
        if (state.value.need == RightsNeed.NOTIFICATIONS) {
            // A session needs none
            answered(isAllowed = false)
            look()
        } else {
            close()
        }
    }

    private fun close() {
        mutableState.value = RightsState()
        val goOn = onEnd
        onEnd = {}
        goOn()
    }
}
