package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.localstorage.AppSettings
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Recomputes the full reminder set from current settings + DB and reconciles the
 * platform notifications. Runs at app launch and on every reminder settings change.
 * Off the main thread (guardrail #6). [clock] is injectable for tests.
 */
class SyncRemindersUseCase(
    private val settings: AppSettings,
    private val dataSource: ReminderDataSource,
    private val notifier: Notifier,
    private val dispatchers: CoroutineDispatchers,
    private val clock: Clock = Clock.System,
) : NoParamUseCase<Unit>() {

    override suspend fun execute(): Unit = withContext(dispatchers.io) {
        val billEnabled = settings.billReminderEnabled.value
        val leaseEnabled = settings.leaseReminderEnabled.value

        if (!billEnabled && !leaseEnabled) {
            notifier.sync(emptyList())
            return@withContext
        }
        if (notifier.authorizationStatus() != ReminderPermission.GRANTED) {
            notifier.sync(emptyList())
            return@withContext
        }

        val zone = TimeZone.currentSystemDefault()
        val now = clock.now()
        val today = now.toLocalDateTime(zone).date
        val offset = settings.reminderOffsetDays.value

        val bills = if (billEnabled) {
            val until = today.plus(ReminderPlanner.FIRE_HORIZON_DAYS + offset, DateTimeUnit.DAY).toString()
            dataSource.upcomingBills(until, ReminderPlanner.MAX_PENDING)
        } else {
            emptyList()
        }

        // Lease reminders use a fixed 30-day lead time (LEASE_OFFSET_DAYS), independent
        // of the user's bill offset — by product design.
        val leases = if (leaseEnabled) {
            val until = today.plus(
                ReminderPlanner.FIRE_HORIZON_DAYS + ReminderPlanner.LEASE_OFFSET_DAYS, DateTimeUnit.DAY,
            ).toString()
            dataSource.expiringLeases(until, ReminderPlanner.MAX_PENDING)
        } else {
            emptyList()
        }

        val config = ReminderPlanner.Config(
            billEnabled = billEnabled,
            billOffsetDays = offset,
            leaseEnabled = leaseEnabled,
            currencyCode = settings.currencyCode.value,
            strings = ReminderStrings(settings.language.value),
        )
        notifier.sync(ReminderPlanner.plan(now, zone, config, bills, leases))
    }
}
