package com.rentzy.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.rentzy.shared.di.initKoin
import com.rentzy.shared.ui.RentzyApp

/** Entry point consumed by the iOS `ContentView` via the `Shared` framework. */
fun MainViewController() = ComposeUIViewController { RentzyApp() }

/** Starts Koin on iOS. Call once from `iOSApp.init()`. */
fun startRentzyKoin() {
    initKoin()
}
