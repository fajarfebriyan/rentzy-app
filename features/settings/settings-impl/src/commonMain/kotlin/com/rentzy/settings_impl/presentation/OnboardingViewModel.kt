package com.rentzy.settings_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.localstorage.AppSettings
import com.rentzy.settings_impl.domain.CreateFirstProperty
import kotlinx.coroutines.launch

/**
 * Drives the 3-step first-run onboarding flow: language/currency, owner
 * profile, then first property. [finish] persists everything to [settings],
 * creates the first property via [createFirstProperty], marks onboarding as
 * complete, and flips [OnboardingState.finished] so the host can navigate away.
 */
class OnboardingViewModel(
    private val settings: AppSettings,
    private val createFirstProperty: CreateFirstProperty,
    private val dispatchers: CoroutineDispatchers,
) : BaseViewModel<OnboardingState>(
    OnboardingState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
    ),
) {
    fun selectLanguage(language: AppLanguage) {
        settings.setLanguage(language)                 // re-labels the whole UI live
        setState { copy(language = language) }
    }

    fun selectCurrency(code: String) = setState { copy(currencyCode = code) }
    fun onName(value: String) = setState { copy(ownerName = value) }
    fun onPhone(value: String) = setState { copy(ownerPhone = value) }
    fun onPropertyName(value: String) = setState { copy(propertyName = value) }
    fun onPropertyAddress(value: String) = setState { copy(propertyAddress = value) }

    fun next() = setState { copy(step = (step + 1).coerceAtMost(2)) }
    fun back() = setState { copy(step = (step - 1).coerceAtLeast(0)) }

    fun finish() {
        val s = currentState
        if (s.propertyName.isBlank()) return
        viewModelScope.launch(dispatchers.io) {
            settings.setLanguage(s.language)
            settings.setCurrencyCode(s.currencyCode)
            settings.setOwnerName(s.ownerName.trim())
            settings.setOwnerPhone(s.ownerPhone.trim())
            runCatching { createFirstProperty(s.propertyName, s.propertyAddress) }
            settings.setOnboardingCompleted(true)
            setState { copy(finished = true) }
        }
    }
}
