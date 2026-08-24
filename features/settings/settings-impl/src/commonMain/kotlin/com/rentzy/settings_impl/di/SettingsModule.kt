package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import org.koin.core.module.Module
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
}
