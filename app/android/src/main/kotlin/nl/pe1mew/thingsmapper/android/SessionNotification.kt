// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.ui.SessionStatus

/** What the user sees of a session while the app is not in front (FDS-2.3). */
internal object SessionNotification {
    const val ID = 1
    private const val CHANNEL = "session"
    private const val NANOS_PER_MS = 1_000_000

    /** Without a sound: the status changes all the time. */
    fun makeChannel(context: Context) {
        val name = context.getString(R.string.channel_session)
        val channel =
            NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** [status] is null while the first text is still on its way. */
    fun of(
        context: Context,
        status: SessionStatus?,
    ): Notification =
        Notification
            .Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(status?.title ?: context.getString(R.string.app_name))
            .setContentText(status?.text)
            .setContentIntent(open(context))
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply {
                if (status?.canStop != false) addAction(stop(context))
                ageOf(status?.lastPacket)
            }.build()

    /** Android counts the age of the last packet by itself, without a new notification (REQ-F-014). */
    private fun Notification.Builder.ageOf(lastPacket: EpochNanos?) {
        setShowWhen(lastPacket != null)
        lastPacket?.let { setWhen(it.value / NANOS_PER_MS) }
    }

    private fun open(context: Context) =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )

    private fun stop(context: Context): Notification.Action {
        val icon = Icon.createWithResource(context, R.drawable.ic_notification)
        val stop =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, StopReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
        return Notification.Action.Builder(icon, context.getString(R.string.stop), stop).build()
    }
}
