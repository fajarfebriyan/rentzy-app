package com.rentzy.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * Schedules reminder alarms and remembers them in SharedPreferences, so they can
 * be cancelled on the next sync and re-armed after a reboot (alarms don't survive one).
 */
internal object ReminderAlarms {

    const val PREFS = "rentzy_reminders"
    private const val KEY_SCHEDULED = "scheduled"
    private const val ACTION_FIRE = "com.rentzy.platform.REMINDER_FIRE"
    const val EXTRA_ID = "id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_BODY = "body"

    @Synchronized
    fun replaceAll(context: Context, reminders: List<ScheduledReminder>) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        load(context).forEach { cancel(context, alarms, it.id) }
        val future = reminders.filter { it.atEpochSeconds * 1000 > System.currentTimeMillis() }
        future.forEach { schedule(context, alarms, it) }
        save(context, future)
    }

    /** Re-arms the remembered reminders that are still in the future (after boot/update). */
    @Synchronized
    fun rescheduleStored(context: Context) {
        replaceAll(context, load(context))
    }

    private fun schedule(context: Context, alarms: AlarmManager, reminder: ScheduledReminder) {
        val intent = fireIntent(context, reminder.id)
            .putExtra(EXTRA_ID, reminder.id)
            .putExtra(EXTRA_TITLE, reminder.title)
            .putExtra(EXTRA_BODY, reminder.body)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Inexact but Doze-friendly; needs no exact-alarm permission. A reminder may
        // arrive a few minutes late, which is fine for "bill due in N days".
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.atEpochSeconds * 1000, pending)
    }

    private fun cancel(context: Context, alarms: AlarmManager, id: String) {
        val pending = PendingIntent.getBroadcast(
            context, 0, fireIntent(context, id), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarms.cancel(pending)
        pending.cancel()
    }

    /** The data URI makes each reminder's PendingIntent distinct without request-code hashing. */
    private fun fireIntent(context: Context, id: String): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(Uri.fromParts("rentzy-reminder", id, null))

    private fun load(context: Context): List<ScheduledReminder> {
        val raw = prefs(context).getString(KEY_SCHEDULED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                ScheduledReminder(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    body = o.getString("body"),
                    atEpochSeconds = o.getLong("at"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, reminders: List<ScheduledReminder>) {
        val array = JSONArray()
        reminders.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("body", it.body)
                    .put("at", it.atEpochSeconds),
            )
        }
        prefs(context).edit().putString(KEY_SCHEDULED, array.toString()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
