package com.rentzy.settings_impl.domain

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.platform.ReportExporter
import com.rentzy.platform.ScheduledReminder
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClearAllDataTest {
    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private val events = mutableListOf<String>()

    private val notifier = object : Notifier {
        override suspend fun authorizationStatus() = ReminderPermission.GRANTED
        override suspend fun requestAuthorization() = ReminderPermission.GRANTED
        override suspend fun sync(reminders: List<ScheduledReminder>) { events += "sync:${reminders.size}" }
    }

    private class Exporter(val fail: Boolean, val events: MutableList<String>) : ReportExporter {
        override suspend fun exportPdf(fileName: String, html: String) = error("unused")
        override suspend fun clearExports() { events += "exports"; if (fail) error("disk") }
    }

    private fun onboardedSettings() = FakeAppSettings(language = AppLanguage.EN).apply {
        setOwnerName("Hendra"); setOwnerPhone("0812"); setOnboardingCompleted(true)
        setBillReminderEnabled(true); setLeaseReminderEnabled(true); setReminderOffsetDays(5)
    }

    @Test fun resets_to_fresh_install_but_keeps_preferences() = runTest {
        val settings = onboardedSettings()
        DefaultClearAllData({ events += "wipe" }, settings, notifier, Exporter(false, events), dispatchers)()

        assertEquals(listOf("sync:0", "wipe", "exports"), events) // reminders cancelled before the wipe
        assertEquals("", settings.ownerName.value)
        assertEquals("", settings.ownerPhone.value)
        assertFalse(settings.onboardingCompleted.value)
        assertFalse(settings.billReminderEnabled.value)
        assertFalse(settings.leaseReminderEnabled.value)
        assertEquals(AppLanguage.EN, settings.language.value)
        assertEquals(5, settings.reminderOffsetDays.value)
    }

    @Test fun a_failed_report_cleanup_does_not_fail_the_wipe() = runTest {
        val settings = onboardedSettings()
        DefaultClearAllData({ events += "wipe" }, settings, notifier, Exporter(true, events), dispatchers)()
        assertFalse(settings.onboardingCompleted.value)
    }

    @Test fun a_failed_database_wipe_keeps_the_user_onboarded() = runTest {
        val settings = onboardedSettings()
        assertFailsWith<IllegalStateException> {
            DefaultClearAllData({ error("db") }, settings, notifier, Exporter(false, events), dispatchers)()
        }
        assertTrue(settings.onboardingCompleted.value)
        assertEquals("Hendra", settings.ownerName.value)
    }
}
