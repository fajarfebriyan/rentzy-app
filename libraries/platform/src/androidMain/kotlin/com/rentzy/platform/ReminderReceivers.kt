package com.rentzy.platform

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * App-supplied pieces of the reminder notification. Set from Application.onCreate,
 * which always runs before any receiver in a fresh process.
 */
object ReminderNotifications {

    const val CHANNEL_ID = "reminders"

    /** Monochrome status-bar icon from the app module; falls back to the launcher icon. */
    @Volatile
    var smallIconRes: Int = 0

    /** Creates or renames the reminder channel (renaming keeps the user's channel settings). */
    fun ensureChannel(context: Context, name: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    internal fun post(context: Context, id: String, title: String, body: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let {
            PendingIntent.getActivity(
                context, id.hashCode(), it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val icon = smallIconRes.takeIf { it != 0 } ?: context.applicationInfo.icon
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked between scheduling and firing: drop silently.
        }
    }
}

/** Fired by AlarmManager at a reminder's time. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderAlarms.EXTRA_ID) ?: return
        val title = intent.getStringExtra(ReminderAlarms.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(ReminderAlarms.EXTRA_BODY).orEmpty()
        ReminderNotifications.post(context, id, title, body)
    }
}

/** Alarms are wiped by a reboot or an app update; re-arm the remembered ones. */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> ReminderAlarms.rescheduleStored(context)
        }
    }
}
