package com.rentzy.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/**
 * iOS local notifications via UNUserNotificationCenter. The app owns all of its
 * notifications, so [sync] clears every pending request before rescheduling.
 */
class IosNotifier : Notifier {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun authorizationStatus(): ReminderPermission =
        suspendCancellableCoroutine { cont ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                cont.resume(
                    when (status) {
                        UNAuthorizationStatusAuthorized,
                        UNAuthorizationStatusProvisional,
                        UNAuthorizationStatusEphemeral,
                        -> ReminderPermission.GRANTED
                        UNAuthorizationStatusNotDetermined -> ReminderPermission.NOT_DETERMINED
                        else -> ReminderPermission.DENIED
                    },
                )
            }
        }

    override suspend fun requestAuthorization(): ReminderPermission =
        suspendCancellableCoroutine { cont ->
            val options = UNAuthorizationOptionAlert or
                UNAuthorizationOptionSound or
                UNAuthorizationOptionBadge
            center.requestAuthorizationWithOptions(options) { granted, _ ->
                cont.resume(if (granted) ReminderPermission.GRANTED else ReminderPermission.DENIED)
            }
        }

    override suspend fun sync(reminders: List<ScheduledReminder>) {
        center.removeAllPendingNotificationRequests()
        val calendar = NSCalendar.currentCalendar
        val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or
            NSCalendarUnitHour or NSCalendarUnitMinute
        reminders.forEach { reminder ->
            val content = UNMutableNotificationContent().apply {
                setTitle(reminder.title)
                setBody(reminder.body)
                setSound(UNNotificationSound.defaultSound)
            }
            val date = NSDate.dateWithTimeIntervalSince1970(reminder.atEpochSeconds.toDouble())
            val components = calendar.components(units, date)
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = components,
                repeats = false,
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = reminder.id,
                content = content,
                trigger = trigger,
            )
            center.addNotificationRequest(request, null)
        }
    }
}
