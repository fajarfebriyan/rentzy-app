package com.rentzy.localstorage.di

import com.rentzy.localstorage.AppSettings
import com.rentzy.localstorage.SettingsStore
import org.koin.core.module.Module
import org.koin.dsl.module

val localStorageModule = module {
    single { SettingsStore(get()) }
    single<AppSettings> { get<SettingsStore>() }
}

/** Provides the platform-specific [com.rentzy.localstorage.AppPreference]. */
expect val platformLocalStorageModule: Module
