package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import com.rentzy.settings_impl.presentation.OnboardingViewModel
import com.rentzy.settings_impl.presentation.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
    viewModel { OnboardingViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }
}
