package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class SettingsState(
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val busy: Boolean = false,          // sample-data seed/clear in progress
    val profileSaved: Boolean = false,  // one-shot confirmation flag
)
