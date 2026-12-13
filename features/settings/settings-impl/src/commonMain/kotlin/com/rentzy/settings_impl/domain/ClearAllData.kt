package com.rentzy.settings_impl.domain

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.DataWiper
import com.rentzy.localstorage.AppSettings
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReportExporter
import kotlinx.coroutines.withContext

/**
 * "Hapus semua data": returns the app to a fresh-install state. Deletes every record,
 * the owner profile, scheduled reminders and exported reports, then re-arms onboarding.
 * Language and the reminder lead time are kept: they are preferences, not user data.
 */
fun interface ClearAllData {
    suspend operator fun invoke()
}

class DefaultClearAllData(
    private val wiper: DataWiper,
    private val settings: AppSettings,
    private val notifier: Notifier,
    private val exporter: ReportExporter,
    private val dispatchers: CoroutineDispatchers,
) : ClearAllData {
    override suspend fun invoke() = withContext(dispatchers.io) {
        // Reminders first, so nothing can fire about data that is about to vanish.
        settings.setBillReminderEnabled(false)
        settings.setLeaseReminderEnabled(false)
        notifier.sync(emptyList())

        wiper.wipe()
        // Exported PDFs sit in the cache; a failure there must not undo a finished wipe.
        runCatching { exporter.clearExports() }

        settings.setOwnerName("")
        settings.setOwnerPhone("")
        settings.setOnboardingCompleted(false)
    }
}
