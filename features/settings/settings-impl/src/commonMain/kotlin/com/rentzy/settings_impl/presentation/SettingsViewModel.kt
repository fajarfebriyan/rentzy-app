package com.rentzy.settings_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.localstorage.AppSettings
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.settings_impl.domain.ClearAllData
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Drives the Pengaturan (Settings) screen: edits + saves the owner profile,
 * changes language, wires the reminder toggle/offset/permission logic, and runs
 * "clear all data".
 *
 * [notifier], [syncReminders] and [clearData] are nullable so unit tests can build this
 * ViewModel without real platform dependencies; Koin always injects the
 * concrete implementations.
 */
class SettingsViewModel(
    private val settings: AppSettings,
    private val notifier: Notifier? = null,
    private val syncReminders: SyncRemindersUseCase? = null,
    private val clearData: ClearAllData? = null,
) : BaseViewModel<SettingsState>(
    SettingsState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
        billReminderEnabled = settings.billReminderEnabled.value,
        leaseReminderEnabled = settings.leaseReminderEnabled.value,
        reminderOffsetDays = settings.reminderOffsetDays.value,
    ),
) {
    fun onName(value: String) = setState { copy(ownerName = value, profileSaved = false) }
    fun onPhone(value: String) = setState { copy(ownerPhone = value, profileSaved = false) }

    fun saveProfile() {
        val s = currentState
        settings.setOwnerName(s.ownerName.trim())
        settings.setOwnerPhone(s.ownerPhone.trim())
        setState { copy(profileSaved = true) }
    }

    fun selectLanguage(language: AppLanguage) {
        settings.setLanguage(language)
        setState { copy(language = language) }
    }

    fun selectCurrency(code: String) {
        settings.setCurrencyCode(code)
        setState { copy(currencyCode = code) }
    }

    fun onToggleBillReminder(enabled: Boolean) = toggleReminder(enabled, isBill = true)

    fun onToggleLeaseReminder(enabled: Boolean) = toggleReminder(enabled, isBill = false)

    fun selectReminderOffset(days: Int) {
        settings.setReminderOffsetDays(days)
        setState { copy(reminderOffsetDays = days) }
        resync()
    }

    fun dismissPermissionHint() = setState { copy(permissionDenied = false) }

    private var billToggleJob: Job? = null
    private var leaseToggleJob: Job? = null

    private fun toggleReminder(enabled: Boolean, isBill: Boolean) {
        // Cancel any in-flight toggle for THIS type so a slow permission check can't
        // resume and overwrite a newer user action (rapid ON->OFF or ON->ON).
        (if (isBill) billToggleJob else leaseToggleJob)?.cancel()

        if (!enabled) {
            persistEnabled(isBill, false)
            setState {
                if (isBill) copy(billReminderEnabled = false, permissionDenied = false)
                else copy(leaseReminderEnabled = false, permissionDenied = false)
            }
            resync()
            return
        }
        val n = notifier ?: return
        val job = viewModelScope.launch {
            val status = n.authorizationStatus()
            val granted = when (status) {
                ReminderPermission.GRANTED -> true
                ReminderPermission.NOT_DETERMINED -> n.requestAuthorization() == ReminderPermission.GRANTED
                ReminderPermission.DENIED -> false
            }
            if (!granted) {
                setState { copy(permissionDenied = true) }
                return@launch
            }
            persistEnabled(isBill, true)
            setState {
                if (isBill) copy(billReminderEnabled = true, permissionDenied = false)
                else copy(leaseReminderEnabled = true, permissionDenied = false)
            }
            resync()
        }
        if (isBill) billToggleJob = job else leaseToggleJob = job
    }

    private fun persistEnabled(isBill: Boolean, enabled: Boolean) {
        if (isBill) settings.setBillReminderEnabled(enabled) else settings.setLeaseReminderEnabled(enabled)
    }

    fun clearAllData() {
        val clear = clearData ?: return
        if (currentState.clearingData) return
        billToggleJob?.cancel()
        leaseToggleJob?.cancel()
        viewModelScope.launch {
            setState { copy(clearingData = true, clearDataFailed = false) }
            try {
                clear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setState { copy(clearingData = false, clearDataFailed = true) }
                return@launch
            }
            setState {
                copy(
                    clearingData = false,
                    dataCleared = true,
                    ownerName = "",
                    ownerPhone = "",
                    billReminderEnabled = false,
                    leaseReminderEnabled = false,
                    permissionDenied = false,
                )
            }
        }
    }

    fun dismissClearDataError() = setState { copy(clearDataFailed = false) }

    private fun resync() {
        val s = syncReminders ?: return
        viewModelScope.launch { s() }
    }
}
