package com.rentzy.platform

/**
 * Schedules offline local notifications for bill due dates and expiring contracts.
 * Android is backed by WorkManager + NotificationManager; iOS by
 * UNUserNotificationCenter.
 *
 * NOTE: platform implementations are stubbed and completed during feature work.
 */
interface Notifier {
    /** Schedule a one-off local notification to fire at [atEpochSeconds]. */
    fun schedule(id: Int, title: String, body: String, atEpochSeconds: Long)

    /** Cancel a previously scheduled notification. */
    fun cancel(id: Int)
}
