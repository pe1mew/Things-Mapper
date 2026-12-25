// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.Recovery

/** What the shell found out while it started the application. */
public data class StartReport(
    val recovery: Recovery,
    val notices: List<StartNotice> = emptyList(),
    /** The folder with the log; null where the app keeps none. */
    val logs: String? = null,
)

/** Something the user has to know at the start; a banner each. */
public sealed interface StartNotice {
    /** Mistakes in the provisioning file (FDS-15.2), one in a line. */
    public data class FileProblems(
        val problems: List<String>,
    ) : StartNotice

    /** This computer has no keyring, so secrets stand as plain text in a file of the user (TDS-5.4). */
    public data object PlainSecrets : StartNotice

    /** The owner lets measurements that fail the upload check go to the custom endpoint (FDS-10.5). */
    public data object SendsFailing : StartNotice
}
