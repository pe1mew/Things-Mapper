// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import kotlinx.coroutines.flow.first
import nl.pe1mew.thingsmapper.core.FixedValues
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ProfileStore
import java.nio.file.Path

internal enum class ProblemKind(
    /** Shown on the start screen; the others are for the diagnostics only. */
    val isError: Boolean = true,
    /** The app starts without the profile or endpoint that has it. */
    val leavesOut: Boolean = isError,
) {
    /** The file that `--config` names is not there; no other one is read instead. */
    NO_FILE,
    UNREADABLE,

    /** Not TOML; nothing of the file is used. */
    SYNTAX,
    UNKNOWN_KEY(leavesOut = false),

    /** This version does not have it yet. */
    NOT_YET(isError = false),

    /** The file never sets the installation id (REQ-C-012). */
    INSTALLATION_ID(isError = false),
    MISSING,
    WRONG_TYPE,
    WRONG_VALUE,

    /** This build has no module for it. */
    NOT_IN_BUILD,
    NOT_ENCRYPTED,

    /** Another profile in the file has the same name, or is active too. */
    TWICE,
    SECRET_MISSING,

    /** Somebody else could read the file with the secret, or it is not ours. */
    SECRET_REFUSED,
}

/** Something wrong in the file; [detail] never holds a secret. */
internal data class ProvisioningProblem(
    val kind: ProblemKind,
    val key: String,
    val line: Int? = null,
    val detail: String = "",
) {
    override fun toString(): String =
        listOf(line?.let { "line $it" }.orEmpty(), key, kind.name, detail).filter { it.isNotEmpty() }.joinToString(": ")
}

internal data class KioskChoice(
    val isOn: Boolean = false,
    /** `auto_start_mapping` (FDS-2.4). */
    val startsMapping: Boolean = false,
)

/** What the provisioning file says (FDS §3.7), or nothing when there is none. */
internal class Provisioning(
    /** The one that was read, if any. */
    val file: Path?,
    val problems: List<ProvisioningProblem>,
    val values: FixedValues = FixedValues(),
    val kiosk: KioskChoice = KioskChoice(),
    val profiles: List<Profile> = emptyList(),
    /** Also of the profiles that are left out because of a problem; null when the file cannot be read. */
    private val names: Set<String>? = emptySet(),
) {
    /**
     * Makes the stored profiles those of the file, beside the user's own. Position modes that the app found out stay
     * for the nodes that the file says nothing about (FDS-4.6).
     */
    suspend fun store(store: ProfileStore) {
        // The file has to be right before a profile goes because it is not in it any longer
        val named = names ?: return
        val stored = store.profiles().first().associateBy { it.id }
        val gone = stored.keys.filter { it.value.startsWith(OF_FILE) && it.value.removePrefix(OF_FILE) !in named }
        gone.forEach { store.delete(it) }
        profiles.forEach { profile ->
            val found = stored[profile.id]?.positionModes.orEmpty().filterValues { !it.setByUser }
            val given = profile.positionModes.keys.map { it.lowercase() }
            store.save(
                profile.copy(
                    positionModes =
                        found.filterKeys { it.lowercase() !in given } + profile.positionModes,
                ),
            )
        }
    }

    companion object {
        private const val OF_FILE = "file:"

        /** The user can not change such a profile, and it goes when it is no longer in the file. */
        fun isOfFile(profile: ProfileId): Boolean = profile.value.startsWith(OF_FILE)

        fun idOf(name: String) = ProfileId(OF_FILE + name)
    }
}
