package com.rentzy.shared.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.home_impl.presentation.HomeScreen
import com.rentzy.localstorage.SettingsStore
import com.rentzy.property_impl.presentation.PropertyListScreen
import com.rentzy.shared.navigation.RentzyDestination
import org.koin.compose.koinInject

/** Root composable shared by Android and iOS. */
@Composable
fun RentzyApp() {
    RentzyTheme {
        RentzyRoot()
    }
}

@Composable
private fun RentzyRoot(settingsStore: SettingsStore = koinInject()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = ShellStrings(language)

    // Single, consistent way to switch top-level tabs — used by the bottom bar
    // AND by in-screen actions (e.g. Beranda quick actions). Mixing this with a
    // plain navigate() for the same routes corrupts saved-state and breaks back.
    val switchTab: (RentzyDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            RentzyBottomBar(
                strings = strings,
                isSelected = { destination ->
                    currentRoute?.hierarchy?.any { it.route == destination.route } == true
                },
                onSelect = switchTab,
            )
        },
    ) { padding ->
        // Only consume the bottom inset from the Scaffold; screens draw their own
        // gradient behind the status bar (edge-to-edge) and pad the top themselves.
        NavHost(
            navController = navController,
            startDestination = RentzyDestination.BERANDA.route,
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable(RentzyDestination.BERANDA.route) {
                HomeScreen(
                    onRecordPayment = { switchTab(RentzyDestination.TAGIHAN) },
                    onAddExpense = { switchTab(RentzyDestination.KEUANGAN) },
                    onNewBill = { switchTab(RentzyDestination.TAGIHAN) },
                    onOpenBills = { switchTab(RentzyDestination.TAGIHAN) },
                    onAddProperty = { switchTab(RentzyDestination.PROPERTI) },
                )
            }
            composable(RentzyDestination.PROPERTI.route) { PropertyListScreen() }
            composable(RentzyDestination.TAGIHAN.route) {
                RentzyEmptyState(strings.bills, strings.comingSoon)
            }
            composable(RentzyDestination.KEUANGAN.route) {
                RentzyEmptyState(strings.finance, strings.comingSoon)
            }
            composable(RentzyDestination.LAINNYA.route) {
                MoreScreen(strings = strings)
            }
        }
    }
}
