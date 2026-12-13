package com.rentzy.shared.di

import com.rentzy.ads.di.adsModule
import com.rentzy.baseclass.di.baseClassModule
import com.rentzy.bills_impl.di.billsModule
import com.rentzy.database.di.databaseModule
import com.rentzy.database.di.platformDatabaseModule
import com.rentzy.finance_impl.di.financeModule
import com.rentzy.home_impl.di.homeModule
import com.rentzy.localstorage.di.localStorageModule
import com.rentzy.localstorage.di.platformLocalStorageModule
import com.rentzy.platform.di.platformModule
import com.rentzy.property_impl.di.propertyModule
import com.rentzy.settings_impl.di.settingsModule
import com.rentzy.tenants_impl.di.tenantsModule
import org.koin.core.module.Module

/** The complete Koin graph for the app, assembled from every module. */
val appModules: List<Module> = listOf(
    // Libraries
    baseClassModule,
    databaseModule,
    platformDatabaseModule,
    localStorageModule,
    platformLocalStorageModule,
    platformModule,
    adsModule,
    // Features
    homeModule,
    propertyModule,
    billsModule,
    tenantsModule,
    financeModule,
    settingsModule,
)
