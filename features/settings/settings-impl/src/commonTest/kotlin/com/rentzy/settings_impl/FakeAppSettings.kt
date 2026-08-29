package com.rentzy.settings_impl

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.localstorage.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeAppSettings(
    language: AppLanguage = AppLanguage.ID,
    currency: String = "IDR",
) : AppSettings {
    private val _language = MutableStateFlow(language)
    override val language: StateFlow<AppLanguage> = _language
    private val _currency = MutableStateFlow(currency)
    override val currencyCode: StateFlow<String> = _currency
    private val _ownerName = MutableStateFlow("")
    override val ownerName: StateFlow<String> = _ownerName
    private val _ownerPhone = MutableStateFlow("")
    override val ownerPhone: StateFlow<String> = _ownerPhone
    private val _onboarded = MutableStateFlow(false)
    override val onboardingCompleted: StateFlow<Boolean> = _onboarded
    private val _reminderOffsetDays = MutableStateFlow(3)
    override val reminderOffsetDays: StateFlow<Int> = _reminderOffsetDays
    private val _billReminderEnabled = MutableStateFlow(false)
    override val billReminderEnabled: StateFlow<Boolean> = _billReminderEnabled
    private val _leaseReminderEnabled = MutableStateFlow(false)
    override val leaseReminderEnabled: StateFlow<Boolean> = _leaseReminderEnabled

    override fun setLanguage(language: AppLanguage) { _language.value = language }
    override fun setCurrencyCode(code: String) { _currency.value = code }
    override fun setOwnerName(name: String) { _ownerName.value = name }
    override fun setOwnerPhone(phone: String) { _ownerPhone.value = phone }
    override fun setOnboardingCompleted(completed: Boolean) { _onboarded.value = completed }
    override fun setReminderOffsetDays(days: Int) { _reminderOffsetDays.value = days }
    override fun setBillReminderEnabled(enabled: Boolean) { _billReminderEnabled.value = enabled }
    override fun setLeaseReminderEnabled(enabled: Boolean) { _leaseReminderEnabled.value = enabled }
}
