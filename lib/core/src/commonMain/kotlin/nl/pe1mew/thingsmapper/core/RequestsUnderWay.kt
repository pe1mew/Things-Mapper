// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** The requests of one target that have no answer yet; belongs to its worker, except [awaitNone]. */
internal class RequestsUnderWay {
    class Sent(
        val item: OutboxItem,
        val prepared: Prepared.Request,
        val job: Job,
    )

    private val sent = mutableMapOf<MeasurementId, Sent>()
    private val count = MutableStateFlow(0)

    val size: Int get() = sent.size

    fun add(new: Sent) {
        sent[new.item.measurementId] = new
        count.value = sent.size
    }

    /** Null when the request for [item] was given up, and the answer came all the same. */
    fun find(item: OutboxItem): Sent? = sent[item.measurementId]?.takeIf { it.item === item }

    /** After the answer is stored: whoever waits for the last one goes on then. */
    fun remove(done: Sent) {
        sent -= done.item.measurementId
        count.value = sent.size
    }

    /** Breaks all of them off; returns their items. */
    fun giveUp(): List<OutboxItem> {
        val broken = sent.values.toList()
        sent.clear()
        broken.forEach { it.job.cancel() }
        count.value = 0
        return broken.map { it.item }
    }

    suspend fun awaitNone() {
        count.first { it == 0 }
    }
}
