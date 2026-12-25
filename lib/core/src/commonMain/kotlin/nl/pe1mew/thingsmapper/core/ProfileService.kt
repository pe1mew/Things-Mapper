// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What saving a profile does beside it; from either of them the app asks first (FDS-1.1, FDS-10.1). */
public data class SaveEffect(
    /** The connection of the session that runs is no longer the one of the profile. */
    val endsSession: Boolean = false,
    /** Measurements that will not be sent. */
    val givesUp: Int = 0,
)

/** The profiles with their secrets, and which of them the next session uses (FDS-1). */
public class ProfileService internal constructor(
    /** One for each kind of network server of this build. */
    public val forms: List<ProfileFieldSpec>,
    private val store: ProfileStore,
    private val secrets: SecretStore,
    private val settings: SettingsStore,
    private val choices: UploadChoices,
    private val sessions: SessionController,
) {
    private val json = ProfileJson(forms)

    public val all: Flow<List<Profile>> = store.profiles()

    /** The profile of the session that runs: it cannot be deleted. */
    public val running: Flow<ProfileId?> = sessions.state.map { it.runningProfile }.distinctUntilChanged()

    /** The owner of the device has chosen the profile in the provisioning file. */
    public val isChoiceFixed: Boolean get() = settings.isFixed(AppSettings.activeProfile)

    /** An empty form of this kind. */
    @OptIn(ExperimentalUuidApi::class)
    public fun new(form: ProfileFieldSpec): Profile {
        val texts = form.fields.associate { it.field to (it.default.ifEmpty { it.presets.firstOrNull().orEmpty() }) }
        return Profile(ProfileId(Uuid.random().toString()), "", form.type, "", usualPort(tls = true)).with(texts)
    }

    /** Null when there is none, or when it cannot be read any more. */
    public suspend fun secretOf(profile: Profile): Secret? = profile.secretRef?.let { secrets.get(it) }

    /** The next session uses this [profile]. One that runs is stopped. */
    public suspend fun activate(profile: ProfileId) {
        if (sessions.state.value.runningProfile != null) sessions.stop()
        settings.set(AppSettings.activeProfile, profile.value)
    }

    /** A copy without the secret, which the user has to enter again: it stays in one place. */
    @OptIn(ExperimentalUuidApi::class)
    public suspend fun duplicate(
        profile: Profile,
        name: String,
    ) {
        store.save(profile.copy(id = ProfileId(Uuid.random().toString()), name = name, secretRef = null))
    }

    /**
     * The [profile] as a file or, [isCompact], as a QR code. It has the key only [withKey]: whoever has the file or a
     * photo of the code can use it (REQ-F-006).
     */
    public suspend fun export(
        profile: Profile,
        withKey: Boolean = false,
        isCompact: Boolean = false,
    ): String {
        check(!profile.id.isOfFile) { "the provisioning file sets ${profile.name}" }
        return json.write(profile, if (withKey) secretOf(profile) else null, isCompact)
    }

    /** What the [text] of a file or a QR code holds. Nothing is stored before [save]. */
    public fun read(text: String): ProfileReading = json.read(text)

    /** With its secret. False while a session runs with it. */
    public suspend fun delete(profile: Profile): Boolean {
        val isFree = sessions.state.value.runningProfile != profile.id && !profile.id.isOfFile
        if (isFree) {
            // First the secret: without its profile nobody would find it again
            profile.secretRef?.let { secrets.delete(it) }
            store.delete(profile.id)
        }
        return isFree
    }

    /** What [save] would do beside it. */
    public suspend fun effectOf(
        profile: Profile,
        secret: Secret,
    ): SaveEffect {
        val now = stored(profile.id) ?: return SaveEffect()
        val isMapped = sessions.state.value.runningProfile == profile.id
        val isAnother = now.connection != profile.connection || secret != (secretOf(now) ?: Secret(""))
        val hasNode = profile.allNodes || profile.deviceIds.isNotEmpty()
        return SaveEffect(
            endsSession = isMapped && (isAnother || !hasNode),
            givesUp = now.switchedOffBy(profile).sumOf { choices.givesUp(it) },
        )
    }

    /** Stores the [profile] and its [secret], which may be empty, with the [effectOf] it. */
    public suspend fun save(
        profile: Profile,
        secret: Secret,
    ) {
        check(!profile.id.isOfFile) { "the provisioning file sets ${profile.name}" }
        val now = stored(profile.id)
        if (effectOf(profile, secret).endsSession) sessions.stop()
        val before = now?.secretRef
        val ref = (before ?: SecretRef(profile.id.value)).takeUnless { secret.reveal().isEmpty() }
        // First the secret, so that no profile names one that is not there
        if (ref != null && secrets.get(ref) != secret) secrets.put(ref, secret)
        val new = profile.copy(secretRef = ref)
        if (now == null) {
            store.save(new)
        } else {
            now.switchedOffBy(profile).forEach { choices.make(it) }
            store.update(profile.id) { new.copy(positionModes = new.modesOver(it)) }
        }
        if (ref == null && before != null) secrets.delete(before)
    }

    private suspend fun stored(profile: ProfileId) = all.first().find { it.id == profile }
}

private val SessionState.runningProfile: ProfileId?
    get() =
        when (this) {
            is SessionState.Idle, is SessionState.Error -> null
            is SessionState.Starting -> session.profileId
            is SessionState.Running -> session.profileId
            is SessionState.Stopping -> session.profileId
        }

/** Without what may change while a session runs. */
private val Profile.connection: Profile
    get() =
        copy(
            name = "",
            deviceIds = emptyList(),
            allNodes = false,
            positionModes = emptyMap(),
            contribute = false,
            sendToCustom = false,
            secretRef = null,
        )

private fun Profile.switchedOffBy(new: Profile): List<UploadChange> =
    listOfNotNull(
        UploadChange.Contribute(id, isOn = false).takeIf { contribute && !new.contribute },
        UploadChange.SendToCustom(id, isOn = false).takeIf { sendToCustom && !new.sendToCustom },
    )

/** What the session has found out of a node in the meantime stays, unless the user has chosen its mode. */
private fun Profile.modesOver(now: Profile): Map<String, NodeMode> {
    fun Profile.names(node: String) = allNodes || deviceIds.any { it.equals(node, ignoreCase = true) }
    val chosen = positionModes.filter { (node, mode) -> names(node) && (mode.setByUser || now.modeOf(node) == null) }
    val found = now.positionModes.filterKeys { node -> names(node) && chosen.keys.none { it.equals(node, true) } }
    return found + chosen
}
