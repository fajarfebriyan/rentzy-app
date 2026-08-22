package com.rentzy.shared.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.home_impl.presentation.HomeScreen
import com.rentzy.property_impl.presentation.PropertyListScreen
import com.rentzy.shared.generated.resources.Res
import com.rentzy.shared.generated.resources.placeholder_bills
import com.rentzy.shared.generated.resources.placeholder_coming_soon
import com.rentzy.shared.generated.resources.placeholder_finance
import com.rentzy.shared.generated.resources.placeholder_more
import com.rentzy.shared.navigation.RentzyDestination
import org.jetbrains.compose.resources.stringResource

/** Root composable shared by Android and iOS. */
@Composable
fun RentzyApp() {
    RentzyTheme {
        RentzyRoot()
    }
}

@Composable
private fun RentzyRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            RentzyBottomBar(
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
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_bills),
                    stringResource(Res.string.placeholder_coming_soon),
                )
            }
            composable(RentzyDestination.KEUANGAN.route) {
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_finance),
                    stringResource(Res.string.placeholder_coming_soon),
                )
            }
            composable(RentzyDestination.LAINNYA.route) {
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_more),
                )
            }
        }
    }
}
