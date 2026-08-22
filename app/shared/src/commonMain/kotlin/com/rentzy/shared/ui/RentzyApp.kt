package com.rentzy.shared.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            RentzyBottomBar(
                strings = strings,
                isSelected = { destination ->
                    currentRoute?.hierarchy?.any { it.route == destination.route } == true
                },
                onSelect = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(RentzyDestination.BERANDA.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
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
                    onRecordPayment = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onAddExpense = { navController.navigate(RentzyDestination.KEUANGAN.route) },
                    onNewBill = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onOpenBills = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onAddProperty = { navController.navigate(RentzyDestination.PROPERTI.route) },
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
                RentzyEmptyState(strings.more)
            }
        }
    }
}
