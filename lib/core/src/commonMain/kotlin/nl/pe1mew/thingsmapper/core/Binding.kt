// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/** One set of node, network source and upload targets in a session (ADR-0014). */
public data class Binding(
    public val id: BindingId,
    /** As it is at the start; the session follows the changes the user makes to it. */
    public val profile: Profile,
    public val link: LinkPort,
    public val config: LinkConfig,
    public val secret: Secret,
    public val adapter: UplinkAdapter,
    /** Which upload items a measurement of this binding gets. */
    public val outbox: OutboxPlan,
)

/** A binding of the running session. */
internal class ActiveBinding(
    val binding: Binding,
) {
    val id: BindingId get() = binding.id

    /** The profile as it is now. */
    val profile = MutableStateFlow(binding.profile)

    /** False after it was stopped by itself; what it has received is still processed. */
    val isRunning = MutableStateFlow(true)

    val usesAppPosition: Flow<Boolean> = profile.combine(isRunning) { now, runs -> runs && now.usesAppPosition }
}
