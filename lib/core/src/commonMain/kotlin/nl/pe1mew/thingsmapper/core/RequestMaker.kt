// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CancellationException

/** What becomes of an item that is due. */
internal sealed interface Prepared {
    class Request(
        val request: HttpRequest,
        val port: UploadTargetPort,
        val session: Session,
    ) : Prepared

    /** It is not sent, for a reason that came up while it waited. */
    class Settled(
        val item: OutboxItem,
    ) : Prepared
}

/** Builds the request of an item from the stored measurement, with the settings of this moment (FDS-10.3). */
internal class RequestMaker(
    private val stores: SessionStores,
    private val rules: UploadRules,
) {
    suspend fun prepare(
        item: OutboxItem,
        config: TargetConfig,
    ): Prepared {
        val measurement = stores.measurements.measurement(item.measurementId)
        val session = measurement?.let { stores.sessions.session(it.sessionId) }
        val port = measurement?.let { rules.port(item.target, it) }
        return when {
            isHeldBack(item) -> {
                Prepared.Settled(item.copy(state = OutboxState.WITHHELD))
            }

            session == null || port == null || !rules.isOn(item.target, session) -> {
                Prepared.Settled(item.copy(state = OutboxState.DISCARDED))
            }

            else -> {
                build(item, port, session) { port.build(measurement, session, config) }
            }
        }
    }

    /** An [item] that was not delivered, as it is kept: the user may have switched something off meanwhile. */
    suspend fun undelivered(
        item: OutboxItem,
        session: Session,
    ): OutboxItem =
        when {
            isHeldBack(item) -> item.copy(state = OutboxState.WITHHELD)
            !rules.isOn(item.target, session) -> item.copy(state = OutboxState.DISCARDED)
            else -> item
        }

    private fun isHeldBack(item: OutboxItem) = item.checkResult != null && !rules.sendsFailing

    /** A fault in here is one of the app; it must not stop the others. */
    private inline fun build(
        item: OutboxItem,
        port: UploadTargetPort,
        session: Session,
        request: () -> HttpRequest,
    ): Prepared =
        @Suppress("TooGenericExceptionCaught")
        try {
            Prepared.Request(request(), port, session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Prepared.Settled(item.copy(state = OutboxState.REJECTED, lastError = "Not built: ${e::class.simpleName}"))
        }
}
