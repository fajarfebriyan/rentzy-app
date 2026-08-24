package com.rentzy.settings_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.database.SampleDataSeeder
import com.rentzy.localstorage.AppSettings
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Drives the Pengaturan (Settings) screen: edits + saves the owner profile,
 * changes language/currency, and runs the dev sample-data seed/clear.
 *
 * [seeder] is nullable so unit tests can build this ViewModel without a real
 * database; Koin always injects the concrete [SampleDataSeeder].
 */
class SettingsViewModel(
    private val settings: AppSettings,
    private val dispatchers: CoroutineDispatchers,
    private val seeder: SampleDataSeeder? = null,
) : BaseViewModel<SettingsState>(
    SettingsState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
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

    fun seedSampleData() = runSeeder { it.seed() }
    fun clearAllData() = runSeeder { it.clear() }

    private fun runSeeder(block: suspend (SampleDataSeeder) -> Unit) {
        val s = seeder ?: return
        if (currentState.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            withContext(dispatchers.io) { block(s) }
            setState { copy(busy = false) }
        }
    }
}
