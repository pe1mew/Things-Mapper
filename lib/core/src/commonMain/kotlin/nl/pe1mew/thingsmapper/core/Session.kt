// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

public enum class SessionEnd {
    STOP,
    ERROR,
    INTERRUPTED,
}

public data class Session(
    val id: SessionId,
    /** Null for an imported session. */
    val profileId: ProfileId?,
    /** A copy, so that the session stays complete when its profile is deleted. */
    val profileName: String,
    /** Of the installation that recorded the session, not of the one that shows it (REQ-C-012). */
    val installationId: InstallationId,
    val platform: String,
    val appVersion: String,
    val startedAt: EpochNanos,
    val endedAt: EpochNanos? = null,
    val endedBy: SessionEnd? = null,
    val imported: Boolean = false,
    val experimentName: String? = null,
)

/** The name an experiment gets until the user types another one (REQ-F-046). */
public fun defaultExperimentName(id: InstallationId): String = "experiment_${id.value}"

/** How often a device was heard in a session, also one that is not mapped (FDS-1.7). */
public data class DeviceHeard(
    val sessionId: SessionId,
    val device: String,
    val mapped: Boolean,
    val uplinks: Long,
    val lastHeard: EpochNanos,
)
