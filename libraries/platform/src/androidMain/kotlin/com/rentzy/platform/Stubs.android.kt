package com.rentzy.platform

/**
 * Android stubs for platform bridges whose real implementations are still pending.
 */

/**
 * No-op reminder sink for Android. The scheduling logic is shared in
 * `settings_impl.reminders.ReminderPlanner` (commonMain); to finish Android,
 * implement these three methods with WorkManager + NotificationManager and the
 * POST_NOTIFICATIONS runtime permission. Do NOT throw here — SyncRemindersUseCase
 * runs at app launch on Android, and throwing would crash startup.
 */
class AndroidNotifier : Notifier {
    override suspend fun authorizationStatus(): ReminderPermission = ReminderPermission.DENIED
    override suspend fun requestAuthorization(): ReminderPermission = ReminderPermission.DENIED
    override suspend fun sync(reminders: List<ScheduledReminder>) = Unit
}
