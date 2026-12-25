// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import nl.pe1mew.thingsmapper.core.Connectivity
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.NetworkKind
import nl.pe1mew.thingsmapper.core.NetworkState
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore

/** A server that answers as a test tells it; nothing leaves the test. */
public class ScriptedHttp : HttpPort {
    public var onRequest: suspend (HttpRequest) -> HttpAnswer = { uploadAnswer(HTTP_OK, """{"success":true}""") }

    /** Every request that was sent, also one that was broken off. */
    public val requests: MutableList<HttpRequest> = mutableListOf()
    public var underWay: Int = 0
        private set
    public var mostAtOnce: Int = 0
        private set

    override suspend fun send(request: HttpRequest): HttpAnswer {
        requests += request
        underWay++
        mostAtOnce = maxOf(mostAtOnce, underWay)
        try {
            return onRequest(request)
        } finally {
            underWay--
        }
    }

    /** What an address answers. */
    public var onGet: suspend (url: String, headers: Map<String, String>) -> HttpAnswer = { _, _ ->
        HttpAnswer.NoAnswer("nothing is there")
    }

    override suspend fun get(
        url: Secret,
        headers: List<HttpHeader>,
    ): HttpAnswer = onGet(url.reveal(), headers.associate { it.name to it.value.reveal() })

    /** How often the connections were given up. */
    public var releases: Int = 0
        private set

    override suspend fun release() {
        releases++
    }

    private companion object {
        const val HTTP_OK = 200
    }
}

public fun uploadAnswer(
    status: Int,
    body: String = "",
    contentType: String? = "application/json",
): HttpAnswer.Response = HttpAnswer.Response(status, contentType, body)

public class ScriptedConnectivity : Connectivity {
    override val network: MutableStateFlow<NetworkState> = MutableStateFlow(NetworkState(true, NetworkKind.WIFI))

    /** Null: no network. */
    public fun change(kind: NetworkKind?) {
        network.value = NetworkState(kind != null, kind)
    }
}

/** Settings that a test can carry over a restart, as text like the file has them. */
public class MemorySettings(
    private val stored: MutableMap<String, String> = mutableMapOf(),
) : SettingsStore {
    private val watched = mutableMapOf<SettingKey<*>, MutableStateFlow<Any?>>()

    @Suppress("UNCHECKED_CAST") // Each key has values of its own type only
    override fun <T> observe(key: SettingKey<T>): StateFlow<T> =
        watched.getOrPut(key) { MutableStateFlow(key.fromText(stored[key.name])) } as StateFlow<T>

    override suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    ) {
        stored[key.name] = key.toText(value)
        watched.filterKeys { it.name == key.name }.forEach { (other, flow) ->
            flow.value =
                other.fromText(stored[key.name])
        }
    }
}

public class MemorySecrets : SecretStore {
    private val stored = mutableMapOf<SecretRef, Secret>()

    /** The names of what is stored. */
    public val names: Set<String> get() = stored.keys.map { it.value }.toSet()

    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ) {
        stored[ref] = value
    }

    override suspend fun get(ref: SecretRef): Secret? = stored[ref]

    override suspend fun delete(ref: SecretRef) {
        stored -= ref
    }
}
