package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class SettingsState(
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val profileSaved: Boolean = false,  // one-shot confirmation flag
    val billReminderEnabled: Boolean = false,
    val leaseReminderEnabled: Boolean = false,
    val reminderOffsetDays: Int = 3,
    val permissionDenied: Boolean = false, // show "enable notifications in Settings" hint
    val clearingData: Boolean = false,     // "clear all data" in progress
    val clearDataFailed: Boolean = false,
    val dataCleared: Boolean = false,      // one-shot: the screen leaves for onboarding
)
