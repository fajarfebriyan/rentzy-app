package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.ClearAllData
import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultClearAllData
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import com.rentzy.settings_impl.presentation.OnboardingViewModel
import com.rentzy.settings_impl.presentation.SettingsViewModel
import com.rentzy.settings_impl.reminders.DaoReminderDataSource
import com.rentzy.settings_impl.reminders.ReminderDataSource
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
    single<ReminderDataSource> { DaoReminderDataSource(get(), get()) }
    single { SyncRemindersUseCase(get(), get(), get(), get()) }
    single<ClearAllData> { DefaultClearAllData(get(), get(), get(), get(), get()) }
    viewModel { OnboardingViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}
