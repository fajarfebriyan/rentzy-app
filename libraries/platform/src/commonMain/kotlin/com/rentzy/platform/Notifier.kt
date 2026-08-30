package com.rentzy.platform

/** One local notification to schedule. [id] is stable ("bill-42" / "lease-7"). */
data class ScheduledReminder(
    val id: String,
    val title: String,
    val body: String,
    val atEpochSeconds: Long,
)

/** Result of checking/requesting the OS notification permission. */
enum class ReminderPermission { GRANTED, DENIED, NOT_DETERMINED }

/**
 * Schedules offline local notifications for bill due dates and expiring leases.
 * iOS is backed by UNUserNotificationCenter; Android (later) by WorkManager +
 * NotificationManager. All "which reminders exist" logic lives in the shared
 * ReminderPlanner — this interface is only the platform execution sink.
 */
interface Notifier {
    /** Current authorization state, without prompting. */
    suspend fun authorizationStatus(): ReminderPermission

    /** Prompt for authorization if NOT_DETERMINED; returns the resulting state. */
    suspend fun requestAuthorization(): ReminderPermission

    /** Remove all app-owned pending notifications, then schedule [reminders]. */
    suspend fun sync(reminders: List<ScheduledReminder>)
}
