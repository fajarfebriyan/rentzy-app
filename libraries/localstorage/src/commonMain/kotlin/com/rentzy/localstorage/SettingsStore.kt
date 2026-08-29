package com.rentzy.localstorage

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The subset of [SettingsStore] that first-run and settings ViewModels depend on.
 * Exists so those ViewModels can be unit-tested with an in-memory fake.
 */
interface AppSettings {
    val language: StateFlow<AppLanguage>
    val currencyCode: StateFlow<String>
    val ownerName: StateFlow<String>
    val ownerPhone: StateFlow<String>
    val onboardingCompleted: StateFlow<Boolean>
    val reminderOffsetDays: StateFlow<Int>
    val billReminderEnabled: StateFlow<Boolean>
    val leaseReminderEnabled: StateFlow<Boolean>

    fun setLanguage(language: AppLanguage)
    fun setCurrencyCode(code: String)
    fun setOwnerName(name: String)
    fun setOwnerPhone(phone: String)
    fun setOnboardingCompleted(completed: Boolean)
    fun setReminderOffsetDays(days: Int)
    fun setBillReminderEnabled(enabled: Boolean)
    fun setLeaseReminderEnabled(enabled: Boolean)
}

/**
 * Typed, observable accessor over [AppPreference] for the app-wide settings that
 * affect the whole UI (language, currency, reminder offset). Backed by StateFlows
 * so changes (e.g. switching language) propagate immediately to Compose.
 */
class SettingsStore(private val prefs: AppPreference) : AppSettings {

    private val _language = MutableStateFlow(loadLanguage())
    override val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _currencyCode = MutableStateFlow(prefs.getString(KEY_CURRENCY, DEFAULT_CURRENCY))
    override val currencyCode: StateFlow<String> = _currencyCode.asStateFlow()

    private val _reminderOffsetDays = MutableStateFlow(prefs.getInt(KEY_REMINDER_OFFSET, DEFAULT_REMINDER_OFFSET))
    override val reminderOffsetDays: StateFlow<Int> = _reminderOffsetDays.asStateFlow()

    private val _billReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_BILL_REMINDER, false))
    override val billReminderEnabled: StateFlow<Boolean> = _billReminderEnabled.asStateFlow()

    private val _leaseReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_LEASE_REMINDER, false))
    override val leaseReminderEnabled: StateFlow<Boolean> = _leaseReminderEnabled.asStateFlow()

    private val _ownerName = MutableStateFlow(prefs.getString(KEY_OWNER_NAME, ""))
    override val ownerName: StateFlow<String> = _ownerName.asStateFlow()

    private val _ownerPhone = MutableStateFlow(prefs.getString(KEY_OWNER_PHONE, ""))
    override val ownerPhone: StateFlow<String> = _ownerPhone.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    override fun setLanguage(language: AppLanguage) {
        prefs.putString(KEY_LANGUAGE, language.name)
        _language.value = language
    }

    override fun setCurrencyCode(code: String) {
        prefs.putString(KEY_CURRENCY, code)
        _currencyCode.value = code
    }

    override fun setReminderOffsetDays(days: Int) {
        prefs.putInt(KEY_REMINDER_OFFSET, days)
        _reminderOffsetDays.value = days
    }

    override fun setBillReminderEnabled(enabled: Boolean) {
        prefs.putBoolean(KEY_BILL_REMINDER, enabled)
        _billReminderEnabled.value = enabled
    }

    override fun setLeaseReminderEnabled(enabled: Boolean) {
        prefs.putBoolean(KEY_LEASE_REMINDER, enabled)
        _leaseReminderEnabled.value = enabled
    }

    override fun setOwnerName(name: String) {
        prefs.putString(KEY_OWNER_NAME, name)
        _ownerName.value = name
    }

    override fun setOwnerPhone(phone: String) {
        prefs.putString(KEY_OWNER_PHONE, phone)
        _ownerPhone.value = phone
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        prefs.putBoolean(KEY_ONBOARDING_DONE, completed)
        _onboardingCompleted.value = completed
    }

    private fun loadLanguage(): AppLanguage =
        runCatching { AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.ID.name)) }
            .getOrDefault(AppLanguage.ID)

    private companion object {
        const val KEY_LANGUAGE = "settings.language"
        const val KEY_CURRENCY = "settings.currency"
        const val KEY_REMINDER_OFFSET = "settings.reminder_offset_days"
        const val KEY_BILL_REMINDER = "settings.bill_reminder_enabled"
        const val KEY_LEASE_REMINDER = "settings.lease_reminder_enabled"
        const val KEY_OWNER_NAME = "settings.owner_name"
        const val KEY_OWNER_PHONE = "settings.owner_phone"
        const val KEY_ONBOARDING_DONE = "settings.onboarding_completed"
        // Indonesian market defaults (until onboarding lets the user choose).
        const val DEFAULT_CURRENCY = "IDR"
        const val DEFAULT_REMINDER_OFFSET = 3
    }
}
