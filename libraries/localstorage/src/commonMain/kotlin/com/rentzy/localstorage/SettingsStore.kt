package com.rentzy.localstorage

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Typed, observable accessor over [AppPreference] for the app-wide settings that
 * affect the whole UI (language, currency, reminder offset). Backed by StateFlows
 * so changes (e.g. switching language) propagate immediately to Compose.
 */
class SettingsStore(private val prefs: AppPreference) {

    private val _language = MutableStateFlow(loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _currencyCode = MutableStateFlow(prefs.getString(KEY_CURRENCY, DEFAULT_CURRENCY))
    val currencyCode: StateFlow<String> = _currencyCode.asStateFlow()

    private val _reminderOffsetDays = MutableStateFlow(prefs.getInt(KEY_REMINDER_OFFSET, DEFAULT_REMINDER_OFFSET))
    val reminderOffsetDays: StateFlow<Int> = _reminderOffsetDays.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.putString(KEY_LANGUAGE, language.name)
        _language.value = language
    }

    fun setCurrencyCode(code: String) {
        prefs.putString(KEY_CURRENCY, code)
        _currencyCode.value = code
    }

    fun setReminderOffsetDays(days: Int) {
        prefs.putInt(KEY_REMINDER_OFFSET, days)
        _reminderOffsetDays.value = days
    }

    private fun loadLanguage(): AppLanguage =
        runCatching { AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.ID.name)) }
            .getOrDefault(AppLanguage.ID)

    private companion object {
        const val KEY_LANGUAGE = "settings.language"
        const val KEY_CURRENCY = "settings.currency"
        const val KEY_REMINDER_OFFSET = "settings.reminder_offset_days"
        // Indonesian market defaults (until onboarding lets the user choose).
        const val DEFAULT_CURRENCY = "IDR"
        const val DEFAULT_REMINDER_OFFSET = 3
    }
}
