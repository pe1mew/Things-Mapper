// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadChange
import nl.pe1mew.thingsmapper.core.UploadSettings
import kotlin.time.Duration.Companion.milliseconds

/** The steps of the first start (FDS-12.1). */
@Immutable
internal data class OnboardingState(
    /** Null until it is known whether this is the first start. */
    val step: OnboardingStep? = null,
    val connecting: Connecting? = null,
    /** Whether the points go to ttnmapper.org; null in a build that cannot send them there. */
    val contributes: Boolean? = null,
    /** The kinds of servers of this build. */
    val networks: List<NetworkServerType> = emptyList(),
    /** A profile can come from a file or a code. */
    val canImport: Boolean = false,
)

internal sealed interface OnboardingEvent {
    /** The button at the foot; also *Skip for now* and *Choose the node later*. */
    data object Next : OnboardingEvent

    data object Back : OnboardingEvent

    data class Contribute(
        val isOn: Boolean,
    ) : OnboardingEvent

    data class Choose(
        val type: NetworkServerType,
    ) : OnboardingEvent

    /** On to the nodes, with the key that is stored already. */
    data object Listen : OnboardingEvent

    data object UseNodes : OnboardingEvent
}

/** Leads from the first start to a map on which one press starts the mapping. Never on the kiosk. */
internal class OnboardingModel(
    private val app: Mapper,
    private val system: SystemParts,
    isKiosk: Boolean,
    private val rights: RightsModel,
    private val onReady: () -> Unit,
) : ScreenModel<OnboardingState, OnboardingEvent>() {
    private val settings = app.settings
    private val steps = OnboardingSteps(app, asksRights = system.rights != null)
    private val connecting = MutableStateFlow<Connecting?>(null)
    private val step =
        MutableStateFlow(
            OnboardingStep.DONE.takeIf { isKiosk || settings.observe(AppSettings.onboarding).value == it },
        )
    private val networks = app.profiles.forms.map { it.type }
    private val canImport = system.files != null

    /** *I have a profile*. */
    val transfer = ProfileTransfer(app, system, viewModelScope, ::brought)

    override val state: StateFlow<OnboardingState> =
        combine(step, connecting, settings.observe(UploadSettings.consent)) { step, connecting, consent ->
            OnboardingState(step, connecting, consent.takeIf { steps.hasPublicMap }, networks, canImport)
        }.asState(OnboardingState(step.value))

    init {
        if (step.value == null) viewModelScope.launch { resume(settings.observe(AppSettings.onboarding).value) }
    }

    override fun on(event: OnboardingEvent) {
        viewModelScope.launch {
            when (event) {
                OnboardingEvent.Next -> next()
                OnboardingEvent.Back -> back()
                is OnboardingEvent.Contribute -> app.choices.make(UploadChange.Consent(event.isOn))
                is OnboardingEvent.Choose -> choose(event.type)
                OnboardingEvent.Listen -> connecting.value?.listen()?.also { go(OnboardingStep.LISTEN) }
                OnboardingEvent.UseNodes -> connecting.value?.useNodes()?.also { next() }
            }
        }
    }

    /** Also after an end of the process halfway (FDS-12.1, *Interruption*). */
    private suspend fun resume(last: OnboardingStep) {
        val profile = app.activeProfile.first()
        val draft = settings.observe(AppSettings.onboardingDraft).value.let(app.profiles::fromDraft)
        when {
            steps.isKnown(last) -> {
                go(OnboardingStep.DONE)
            }

            last == OnboardingStep.SERVER && draft != null -> {
                open(draft, isNew = true)
                go(last)
            }

            last == OnboardingStep.SERVER || last == OnboardingStep.LISTEN -> {
                if (profile == null) go(OnboardingStep.NETWORK) else listenWith(profile)
            }

            else -> {
                go(last)
            }
        }
    }

    private suspend fun next() {
        val now = step.value ?: return
        connecting.value?.stop()
        go(steps.after(now))
    }

    private suspend fun back() {
        val now = step.value ?: return
        if (now == OnboardingStep.RIGHTS) rights.leave()
        val before = steps.before(now, isConnecting = connecting.value != null)
        connecting.value?.run { if (before == OnboardingStep.LISTEN) listen() else stop() }
        go(before)
    }

    private suspend fun go(to: OnboardingStep) {
        settings.set(AppSettings.onboarding, to)
        if (to == OnboardingStep.DONE) settings.set(AppSettings.onboardingDraft, "")
        val isEnd = to == OnboardingStep.DONE && step.value != null
        step.value = to
        if (to == OnboardingStep.RIGHTS && system.rights != null) {
            rights.introduce { viewModelScope.launch { next() } }
        }
        if (isEnd) onReady()
    }

    private suspend fun choose(type: NetworkServerType) {
        // What was filled in for the same kind of server is still there
        if (connecting.value
                ?.form
                ?.spec
                ?.type != type
        ) {
            open(app.profiles.new(app.profiles.forms.first { it.type == type }), isNew = true)
        }
        go(OnboardingStep.SERVER)
    }

    private suspend fun open(
        profile: Profile,
        isNew: Boolean,
    ): Connecting {
        val scope = CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext.job))
        val key = app.profiles.secretOf(profile) ?: Secret("")
        val new =
            Connecting(app, system.files, EditorStart(profile, key, isNew), scope) {
                // The user may have gone back in the meantime
                if (step.value == OnboardingStep.SERVER) go(OnboardingStep.LISTEN)
            }
        connecting.getAndUpdate { new }?.close()
        scope.launch {
            snapshotFlow { if (new.isAccepted) "" else new.form.draft() }.collectLatest { draft ->
                // Until the typing has come to rest
                delay(REST)
                settings.set(AppSettings.onboardingDraft, draft)
            }
        }
        return new
    }

    private suspend fun listenWith(profile: Profile) {
        open(profile, isNew = false).listen()
        go(OnboardingStep.LISTEN)
    }

    /** Out of a file or a code: what it lacks is asked. */
    private suspend fun brought(profile: Profile) {
        if (app.profiles.running.first() == null) app.profiles.activate(profile.id)
        when {
            profile.secretRef == null && app.profiles.needsKey(profile) -> {
                open(profile, isNew = true)
                go(OnboardingStep.SERVER)
            }

            profile.hasNode -> {
                next()
            }

            else -> {
                listenWith(profile)
            }
        }
    }

    private companion object {
        val REST = 300.milliseconds
    }
}

/** Which steps there are, for this build and this device. */
internal class OnboardingSteps(
    private val app: Mapper,
    private val asksRights: Boolean,
) {
    private val settings = app.settings
    val hasPublicMap: Boolean = TargetId.TTNMAPPER in app.uploads.status.keys

    /** Of an installation that was used before there were steps, or whose owner has answered them all (FDS §3.7). */
    suspend fun isKnown(last: OnboardingStep): Boolean {
        val isUsed =
            app.profiles.all
                .first()
                .any { !it.id.isOfFile }
        return last == OnboardingStep.WELCOME && (isUsed || after(last) == OnboardingStep.DONE)
    }

    suspend fun after(step: OnboardingStep): OnboardingStep =
        way.drop(way.indexOf(step.main) + 1).first { isNeeded(it) }

    suspend fun before(
        step: OnboardingStep,
        isConnecting: Boolean,
    ): OnboardingStep =
        when {
            step == OnboardingStep.LISTEN -> OnboardingStep.SERVER
            step == OnboardingStep.SERVER -> OnboardingStep.NETWORK
            step == OnboardingStep.RIGHTS && isConnecting -> OnboardingStep.LISTEN
            else -> way.take(way.indexOf(step)).last { isNeeded(it) }
        }

    private suspend fun isNeeded(step: OnboardingStep): Boolean =
        when (step) {
            OnboardingStep.YOUR_DATA -> {
                !settings.isFixed(UploadSettings.consent)
            }

            OnboardingStep.NETWORK -> {
                app.profiles.all
                    .first()
                    .none { it.id.isOfFile }
            }

            OnboardingStep.RIGHTS -> {
                asksRights || needsSource()
            }

            else -> {
                true
            }
        }

    /** A computer does not know by itself where the position comes from. */
    private suspend fun needsSource() =
        app.activeProfile.first()?.usesAppPosition != false && !settings.isFixed(ReceiverSettings.source)

    private companion object {
        val way =
            OnboardingStep.entries.filter { it == it.main }
    }
}

/** The one of the four that the user counts, which the screens of a connection share. */
internal val OnboardingStep.main: OnboardingStep
    get() = if (this == OnboardingStep.SERVER || this == OnboardingStep.LISTEN) OnboardingStep.NETWORK else this
