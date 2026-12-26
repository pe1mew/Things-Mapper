// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.phone.position

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.HandlerThread
import android.os.Looper

/** A source that Android tells of the position. */
public abstract class PhoneSource(
    protected val context: Context,
) : WhileAllowed(isAllowed = { context.checkSelfPermission(ACCESS_FINE_LOCATION) == PERMISSION_GRANTED }) {
    /** Everything that Android tells comes in on one thread of its own, where the height may take its time. */
    final override suspend fun listen() {
        val thread = HandlerThread("position").apply { start() }
        try {
            listen(thread.looper)
        } finally {
            thread.quitSafely()
        }
    }

    protected abstract suspend fun listen(looper: Looper)
}
