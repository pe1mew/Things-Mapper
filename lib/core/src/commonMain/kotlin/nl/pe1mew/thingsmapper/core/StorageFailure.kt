// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CancellationException

/** The database refused a read or a write; it ends the session (FDS §5.1). */
internal class StorageFailure(
    cause: Exception,
) : Exception(cause.message ?: cause.toString(), cause)

/** Runs [block], and turns every exception of the database into a [StorageFailure]. */
internal suspend fun <T> storing(block: suspend () -> T): T =
    @Suppress("TooGenericExceptionCaught") // Every platform has exceptions of its own
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw StorageFailure(e)
    }
