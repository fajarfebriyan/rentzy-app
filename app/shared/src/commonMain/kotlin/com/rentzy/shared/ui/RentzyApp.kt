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
import com.rentzy.shared.navigation.RentzyDestination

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
                        popUpTo(RentzyDestination.DASHBOARD.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = RentzyDestination.DASHBOARD.route,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            composable(RentzyDestination.DASHBOARD.route) { HomeScreen() }
            composable(RentzyDestination.PROPERTIES.route) { PropertyListScreen() }
            composable(RentzyDestination.TENANTS.route) {
                RentzyEmptyState("Tenants", "Coming soon")
            }
            composable(RentzyDestination.BILLS.route) {
                RentzyEmptyState("Bills", "Coming soon")
            }
            composable(RentzyDestination.MORE.route) {
                RentzyEmptyState("More", "Reports, expenses & settings — coming soon")
            }
        }
    }
}
