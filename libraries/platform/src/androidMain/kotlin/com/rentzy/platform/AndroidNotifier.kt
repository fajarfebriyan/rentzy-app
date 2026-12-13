package com.rentzy.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Android local reminders: AlarmManager fires [ReminderReceiver], which posts the
 * notification. Which reminders exist is decided by the shared ReminderPlanner;
 * this class only checks/requests permission and reconciles the alarms.
 */
class AndroidNotifier(
    private val context: Context,
    private val gateway: NotificationPermissionGateway,
) : Notifier {

    private val prefs by lazy {
        context.getSharedPreferences(ReminderAlarms.PREFS, Context.MODE_PRIVATE)
    }

    override suspend fun authorizationStatus(): ReminderPermission {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return if (enabled) ReminderPermission.GRANTED else ReminderPermission.DENIED
        }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return if (enabled) ReminderPermission.GRANTED else ReminderPermission.DENIED

        val askedBefore = prefs.getBoolean(KEY_ASKED, false)
        val canAskAgain = withContext(Dispatchers.Main) {
            gateway.currentHost()?.shouldShowNotificationRationale() ?: false
        }
        return if (!askedBefore || canAskAgain) ReminderPermission.NOT_DETERMINED else ReminderPermission.DENIED
    }

    override suspend fun requestAuthorization(): ReminderPermission {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return authorizationStatus()
        val host = gateway.currentHost() ?: return authorizationStatus()
        val granted = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                host.requestNotificationPermission { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        }
        prefs.edit().putBoolean(KEY_ASKED, true).apply()
        return if (granted) authorizationStatus() else ReminderPermission.DENIED
    }

    override suspend fun sync(reminders: List<ScheduledReminder>) = withContext(Dispatchers.IO) {
        ReminderAlarms.replaceAll(context, reminders)
    }

    private companion object {
        const val KEY_ASKED = "notification_permission_asked"
    }
}
