package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {

    private fun vm(settings: FakeAppSettings = FakeAppSettings()) =
        SettingsViewModel(settings)

    @Test fun edits_and_saves_profile_to_settings() {
        val settings = FakeAppSettings()
        val vm = vm(settings)
        vm.onName("Hendra")
        vm.onPhone("0812")
        vm.saveProfile()
        assertEquals("Hendra", settings.ownerName.value)
        assertEquals("0812", settings.ownerPhone.value)
    }

    @Test fun selecting_language_and_currency_updates_settings() {
        val settings = FakeAppSettings(language = AppLanguage.ID)
        val vm = vm(settings)
        vm.selectLanguage(AppLanguage.EN)
        vm.selectCurrency("USD")
        assertEquals(AppLanguage.EN, settings.language.value)
        assertEquals("USD", settings.currencyCode.value)
    }
}
