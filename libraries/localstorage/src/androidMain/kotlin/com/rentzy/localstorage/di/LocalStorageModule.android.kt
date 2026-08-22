package com.rentzy.localstorage.di

import android.content.Context
import com.rentzy.localstorage.AppPreference
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformLocalStorageModule: Module = module {
    single {
        AppPreference(
            androidContext().getSharedPreferences("rentzy_prefs", Context.MODE_PRIVATE),
        )
    }
}
