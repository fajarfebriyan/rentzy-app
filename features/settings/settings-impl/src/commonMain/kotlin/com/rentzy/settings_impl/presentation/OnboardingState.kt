package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class OnboardingState(
    val step: Int = 0,                       // 0 = language/currency, 1 = profile, 2 = property
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val propertyName: String = "",
    val propertyAddress: String = "",
    val finished: Boolean = false,           // one-shot: host navigates to Beranda when true
) {
    val canAdvanceFromProfile: Boolean get() = ownerName.isNotBlank()
    val canFinish: Boolean get() = propertyName.isNotBlank()
}
