package com.rentzy.platform

/**
 * Placeholder platform bridges. Real implementations land during feature development.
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

class AndroidReportExporter : ReportExporter {
    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("Android PDF export lands in Task 10")
}
