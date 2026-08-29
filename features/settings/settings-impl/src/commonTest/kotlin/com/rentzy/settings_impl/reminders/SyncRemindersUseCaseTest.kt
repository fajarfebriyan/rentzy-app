package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.platform.ScheduledReminder
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SyncRemindersUseCaseTest {

    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private val fixedNow = LocalDate(2026, 8, 1).atTime(0, 0).toInstant(TimeZone.currentSystemDefault())
    private val clock = object : Clock { override fun now(): Instant = fixedNow }

    private class FakeNotifier(var status: ReminderPermission) : Notifier {
        var synced: List<ScheduledReminder>? = null
        var syncCount = 0
        override suspend fun authorizationStatus() = status
        override suspend fun requestAuthorization() = status
        override suspend fun sync(reminders: List<ScheduledReminder>) { synced = reminders; syncCount++ }
    }

    private class FakeDataSource(
        val bills: List<ReminderPlanner.BillInput> = emptyList(),
        val leases: List<ReminderPlanner.LeaseInput> = emptyList(),
    ) : ReminderDataSource {
        override suspend fun upcomingBills(untilIsoDate: String, limit: Int) = bills
        override suspend fun expiringLeases(untilIsoDate: String, limit: Int) = leases
    }

    private fun useCase(
        settings: FakeAppSettings,
        notifier: FakeNotifier,
        data: FakeDataSource = FakeDataSource(),
    ) = SyncRemindersUseCase(settings, data, notifier, dispatchers, clock)

    @Test fun clears_all_when_no_type_enabled() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings()
        useCase(settings, notifier).invoke()
        assertEquals(emptyList(), notifier.synced)
    }

    @Test fun clears_all_when_permission_not_granted() = runTest {
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) }
        val data = FakeDataSource(bills = listOf(ReminderPlanner.BillInput(1, 100.0, LocalDate(2026, 8, 20), "B", "U")))
        useCase(settings, notifier, data).invoke()
        assertEquals(emptyList(), notifier.synced)
    }

    @Test fun schedules_enabled_reminders_when_granted() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) }
        val data = FakeDataSource(bills = listOf(ReminderPlanner.BillInput(42, 100.0, LocalDate(2026, 8, 20), "B", "U")))
        useCase(settings, notifier, data).invoke()
        assertEquals(1, notifier.synced?.size)
        assertEquals("bill-42", notifier.synced!![0].id)
    }

    @Test fun schedules_lease_reminders_when_enabled_and_granted() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings().apply { setLeaseReminderEnabled(true) }
        val data = FakeDataSource(leases = listOf(ReminderPlanner.LeaseInput(7, LocalDate(2026, 9, 30), "Sara", "Unit A")))
        useCase(settings, notifier, data).invoke()
        assertEquals(1, notifier.synced?.size)
        assertEquals("lease-7", notifier.synced!![0].id)
    }

    @Test fun ignores_disabled_type_data() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) }
        val data = FakeDataSource(
            bills = listOf(ReminderPlanner.BillInput(42, 100.0, LocalDate(2026, 8, 20), "B", "U")),
            leases = listOf(ReminderPlanner.LeaseInput(7, LocalDate(2026, 9, 30), "S", "A")),
        )
        useCase(settings, notifier, data).invoke()
        assertTrue(notifier.synced!!.all { it.id.startsWith("bill-") })
    }
}
