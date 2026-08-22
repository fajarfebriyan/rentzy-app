package com.rentzy.shared.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin

/**
 * Starts Koin with the full [appModules] graph. Platform entry points call this
 * once at startup: Android from `RentzyApplication`, iOS from `startRentzyKoin()`.
 *
 * [appDeclaration] lets the caller add platform config (e.g. `androidContext`).
 */
fun initKoin(appDeclaration: KoinApplication.() -> Unit = {}) = startKoin {
    appDeclaration()
    modules(appModules)
}
