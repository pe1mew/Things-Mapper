// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.jvm.JvmInline

/** Everything that one uplink writes, in one transaction (TDS-5.2). */
public data class StoredUplink(
    val measurement: Measurement,
    val gateways: List<Gateway>,
    /** Empty while the position is provisional. */
    val outbox: List<OutboxItem>,
)

/** The database of sessions and measurements; its queries grow with their users (WP-2.5). */
public interface MeasurementStore {
    public suspend fun storeUplink(uplink: StoredUplink)

    /** Streams a session in the order of time, for the map and for exports. */
    public fun measurements(session: SessionId): Flow<Measurement>
}

/** Which waiting items are given up (TDS-5.2). */
public sealed interface DiscardScope {
    /** At *Stop*. */
    public data object Everything : DiscardScope

    /** When an upload is switched off: of a [target], or only of its sessions with one [profile]. */
    public data class Switch(
        val target: TargetId,
        val profile: ProfileId? = null,
    ) : DiscardScope
}

public interface OutboxStore {
    /** Takes at most [limit] items that are due, oldest first, and marks them as under way. */
    public suspend fun nextBatch(
        target: TargetId,
        limit: Int,
    ): List<OutboxItem>

    /** Stores an item after its answer. */
    public suspend fun save(item: OutboxItem)

    /** Returns the number of items given up. */
    public suspend fun discard(scope: DiscardScope): Int

    /** *Upload again*; returns the number of items that wait again. */
    public suspend fun release(session: SessionId): Int

    public suspend fun state(target: TargetId): TargetState

    public suspend fun save(state: TargetState)
}

/** A password, key or token. Its text appears only where it is used, never in a log. */
public class Secret(
    private val value: String,
) {
    public fun reveal(): String = value

    override fun toString(): String = "***"

    override fun equals(other: Any?): Boolean = other is Secret && other.value == value

    override fun hashCode(): Int = value.hashCode()
}

/** The name under which a secret is kept. */
@JvmInline
public value class SecretRef(
    public val value: String,
)

public interface SecretStore {
    public suspend fun put(
        ref: SecretRef,
        value: Secret,
    )

    public suspend fun get(ref: SecretRef): Secret?

    public suspend fun delete(ref: SecretRef)
}

public data class SettingKey<T>(
    val name: String,
    val default: T,
)

public interface SettingsStore {
    public fun <T> observe(key: SettingKey<T>): StateFlow<T>

    public suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    )
}
