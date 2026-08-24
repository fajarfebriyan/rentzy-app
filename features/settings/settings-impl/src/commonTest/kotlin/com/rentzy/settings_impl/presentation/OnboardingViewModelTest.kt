package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private class RecordingCreate : com.rentzy.settings_impl.domain.CreateFirstProperty {
        val calls = mutableListOf<Pair<String, String>>()
        override suspend fun invoke(name: String, address: String): Long {
            calls.add(name to address); return 1L
        }
    }

    private fun vm(settings: FakeAppSettings = FakeAppSettings(), create: RecordingCreate = RecordingCreate()) =
        OnboardingViewModel(settings, create, dispatchers)

    @Test fun profile_step_gates_on_blank_name() {
        val vm = vm()
        assertFalse(vm.state.value.canAdvanceFromProfile)
        vm.onName("Hendra")
        assertTrue(vm.state.value.canAdvanceFromProfile)
    }

    @Test fun selecting_language_updates_settings_live() {
        val settings = FakeAppSettings(language = AppLanguage.ID)
        val vm = vm(settings)
        vm.selectLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, settings.language.value)
        assertEquals(AppLanguage.EN, vm.state.value.language)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun finish_persists_everything_creates_property_and_signals_done() = runTest(testDispatcher) {
        val settings = FakeAppSettings()
        val create = RecordingCreate()
        val vm = vm(settings, create)
        vm.selectLanguage(AppLanguage.EN)
        vm.onName("Hendra")
        vm.onPhone("0812")
        vm.onPropertyName("Kos Melati")
        vm.onPropertyAddress("Jl. Melati 12")
        vm.finish()
        advanceUntilIdle()

        assertEquals("Hendra", settings.ownerName.value)
        assertEquals("0812", settings.ownerPhone.value)
        assertEquals(AppLanguage.EN, settings.language.value)
        assertTrue(settings.onboardingCompleted.value)
        assertEquals(listOf("Kos Melati" to "Jl. Melati 12"), create.calls)
        assertTrue(vm.state.value.finished)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun finish_is_noop_when_property_name_blank() = runTest(testDispatcher) {
        val settings = FakeAppSettings()
        val vm = vm(settings)
        vm.finish()
        advanceUntilIdle()
        assertFalse(settings.onboardingCompleted.value)
        assertFalse(vm.state.value.finished)
    }
}
