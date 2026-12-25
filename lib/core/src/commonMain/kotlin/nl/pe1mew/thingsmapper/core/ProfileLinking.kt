// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow

/** The network's part of one editing of a profile (FDS-1.2, FDS-1.4). It stores nothing. */
public class ProfileLinking internal constructor(
    private val networks: List<NetworkSourceModule>,
    private val network: MapperNetwork,
    private val deps: InterfaceDeps,
    private val redactor: Redactor,
) {
    private val answers = mutableMapOf<Pair<String, Secret>, KeyAnswer>()

    /** Whether a server of this [type] can say what a key is for. */
    public fun knowsKeys(type: NetworkServerType): Boolean = module(type)?.keyLookup(network.http) != null

    /** Asks once for each [host] and [key], and again only when there was no answer. */
    public suspend fun ask(
        type: NetworkServerType,
        host: String,
        key: Secret,
    ): KeyAnswer {
        answers[host to key]?.let { return it }
        redactor.remember(key)
        val answer = module(type)?.keyLookup(network.http)?.ask(host, key) ?: KeyAnswer.NoAnswer
        if (answer != KeyAnswer.NoAnswer) answers[host to key] = answer
        return answer
    }

    /** How a session with this [profile] would connect, and what it would listen to. */
    public fun config(profile: Profile): LinkConfig? = module(profile.type)?.config(profile)

    /** Listens to all nodes of the application for as long as it is collected. */
    public fun test(
        profile: Profile,
        secret: Secret,
    ): Flow<ConnectionTestState> {
        redactor.remember(secret)
        return ConnectionTest(checkNotNull(module(profile.type)), deps).run(profile, secret)
    }

    /** Whose certificates [pem] holds, to show them. */
    public fun subjects(pem: String): List<String> = network.certificates.subjects(pem)

    private fun module(type: NetworkServerType) = networks.find { it.adapter.type == type }
}
