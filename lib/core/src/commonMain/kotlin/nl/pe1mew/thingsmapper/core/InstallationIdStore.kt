// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Keeps the id of this installation, apart from everything that is copied, exported or reset (REQ-C-012). */
public interface InstallationIdStore {
    /** Makes and stores the id at the first call; after that it is always the same. */
    public suspend fun get(): InstallationId
}

/** What the diagnostics should know of the installation id (FDS §3.8). */
public sealed interface InstallationIdNotice {
    /** The data came from another machine, or the [old] id could not be read. */
    public data class Renewed(
        val old: InstallationId?,
        val new: InstallationId,
    ) : InstallationIdNotice

    /** This machine does not say who it is, so a copy to another one cannot be noticed. */
    public data object MachineUnknown : InstallationIdNotice
}
