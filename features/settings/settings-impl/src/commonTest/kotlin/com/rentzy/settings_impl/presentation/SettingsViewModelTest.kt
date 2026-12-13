package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsViewModelTest {
    @BeforeTest fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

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

    @Test fun clearing_all_data_signals_the_screen_and_resets_profile_state() {
        var calls = 0
        val vm = SettingsViewModel(FakeAppSettings(), clearData = { calls++ })
        vm.onName("Hendra")
        vm.clearAllData()
        assertEquals(1, calls)
        val s = vm.state.value
        assertTrue(s.dataCleared)
        assertFalse(s.clearingData)
        assertEquals("", s.ownerName)
    }

    @Test fun a_failed_clear_reports_an_error_and_stays_put() {
        val vm = SettingsViewModel(FakeAppSettings(), clearData = { error("db") })
        vm.clearAllData()
        val s = vm.state.value
        assertTrue(s.clearDataFailed)
        assertFalse(s.dataCleared)
        vm.dismissClearDataError()
        assertFalse(vm.state.value.clearDataFailed)
    }
}
