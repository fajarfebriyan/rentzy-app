package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {
    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(settings: FakeAppSettings = FakeAppSettings()) =
        SettingsViewModel(settings, dispatchers)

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
