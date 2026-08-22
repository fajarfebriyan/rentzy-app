package com.rentzy.localstorage.di

import com.rentzy.localstorage.AppPreference
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformLocalStorageModule: Module = module {
    single { AppPreference() }
}
