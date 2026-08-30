package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.platform.ScheduledReminder
import com.rentzy.settings_impl.FakeAppSettings
import com.rentzy.settings_impl.reminders.FakeReminderDataSource
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsReminderViewModelTest {
    // The ViewModel's toggle flow uses viewModelScope.launch (Dispatchers.Main).
    // Route Main to an eager test dispatcher so those coroutines run synchronously
    // and assertions can read the resulting state immediately.
    @BeforeTest fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private class FakeNotifier(var status: ReminderPermission) : Notifier {
        var requested = false
        override suspend fun authorizationStatus() = status
        override suspend fun requestAuthorization(): ReminderPermission { requested = true; return status }
        override suspend fun sync(reminders: List<ScheduledReminder>) = Unit
    }

    private fun vm(settings: FakeAppSettings, notifier: FakeNotifier): SettingsViewModel {
        val sync = SyncRemindersUseCase(settings, FakeReminderDataSource(), notifier, dispatchers)
        return SettingsViewModel(settings, dispatchers, seeder = null, notifier = notifier, syncReminders = sync)
    }

    @Test fun enabling_bill_reminder_with_permission_persists_and_updates_state() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertTrue(settings.billReminderEnabled.value)
        assertTrue(vm.state.value.billReminderEnabled)
        assertFalse(vm.state.value.permissionDenied)
    }

    @Test fun enabling_when_not_determined_requests_permission() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.NOT_DETERMINED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertTrue(notifier.requested)
    }

    @Test fun enabling_when_denied_keeps_off_and_flags_hint() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertFalse(settings.billReminderEnabled.value)
        assertFalse(vm.state.value.billReminderEnabled)
        assertTrue(vm.state.value.permissionDenied)
    }

    @Test fun disabling_reminder_persists_without_permission_check() {
        val settings = FakeAppSettings().apply { setLeaseReminderEnabled(true) }
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val vm = vm(settings, notifier)
        vm.onToggleLeaseReminder(false)
        assertFalse(settings.leaseReminderEnabled.value)
        assertFalse(vm.state.value.leaseReminderEnabled)
    }

    @Test fun selecting_offset_persists() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val vm = vm(settings, notifier)
        vm.selectReminderOffset(5)
        assertEquals(5, settings.reminderOffsetDays.value)
        assertEquals(5, vm.state.value.reminderOffsetDays)
    }

    private class GatedNotifier(
        private val gate: CompletableDeferred<Unit>,
        private val status: ReminderPermission,
    ) : Notifier {
        override suspend fun authorizationStatus(): ReminderPermission { gate.await(); return status }
        override suspend fun requestAuthorization() = status
        override suspend fun sync(reminders: List<ScheduledReminder>) = Unit
    }

    @Test fun disable_during_pending_enable_wins_no_stale_reenable() = runTest {
        val gate = CompletableDeferred<Unit>()
        val settings = FakeAppSettings()
        val notifier = GatedNotifier(gate, ReminderPermission.GRANTED)
        val sync = SyncRemindersUseCase(settings, FakeReminderDataSource(), notifier, dispatchers)
        val vm = SettingsViewModel(settings, dispatchers, seeder = null, notifier = notifier, syncReminders = sync)

        vm.onToggleBillReminder(true)   // launches, suspends on gate.await()
        vm.onToggleBillReminder(false)  // synchronous: cancels the pending enable, persists OFF
        gate.complete(Unit)             // cancelled enable must NOT resume its body

        assertFalse(settings.billReminderEnabled.value)
        assertFalse(vm.state.value.billReminderEnabled)
    }
}
