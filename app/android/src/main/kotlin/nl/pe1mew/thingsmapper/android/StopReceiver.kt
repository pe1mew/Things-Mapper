// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** *Stop* of the notification; the service keeps the process while the session ends. */
internal class StopReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) = (context.applicationContext as ThingsMapperApplication).stopSession()
}
