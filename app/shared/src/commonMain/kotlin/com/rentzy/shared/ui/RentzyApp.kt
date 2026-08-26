package com.rentzy.shared.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import com.rentzy.bills_impl.presentation.BillsListScreen
import com.rentzy.bills_impl.presentation.NewBillScreen
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.finance_impl.presentation.FinanceScreen
import com.rentzy.home_impl.presentation.HomeScreen
import com.rentzy.localstorage.SettingsStore
import com.rentzy.property_impl.presentation.PropertyDetailScreen
import com.rentzy.property_impl.presentation.PropertyFormScreen
import com.rentzy.property_impl.presentation.PropertyListScreen
import com.rentzy.property_impl.presentation.UnitDetailScreen
import com.rentzy.property_impl.presentation.UnitFormScreen
import com.rentzy.settings_impl.presentation.OnboardingScreen
import com.rentzy.settings_impl.presentation.SettingsScreen
import com.rentzy.settings_impl.presentation.SplashScreen
import com.rentzy.shared.navigation.RentzyDestination
import com.rentzy.tenants_impl.presentation.LeaseFormScreen
import com.rentzy.tenants_impl.presentation.TenantDetailScreen
import com.rentzy.tenants_impl.presentation.TenantsListScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** Duration of the page push/pop fade animation, shared across platforms. */
private const val NAV_TRANSITION_MS = 300

/** Root composable shared by Android and iOS. */
@Composable
fun RentzyApp() {
    RentzyTheme {
        RentzyRoot()
    }
}

@Composable
private fun RentzyRoot(
    settingsStore: SettingsStore = koinInject(),
    refreshBills: RefreshBillsUseCase = koinInject(),
) {
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { runCatching { refreshBills() } } }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = ShellStrings(language)

    val topLevelRoutes = RentzyDestination.topLevel.map { it.route }.toSet()
    val showBottomBar = currentRoute?.hierarchy?.any { it.route in topLevelRoutes } == true

    val switchTab: (RentzyDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            // Anchor to the home tab, not the NavHost start (which is the one-shot
            // "splash" route and is popped off once the launch gate runs). Popping to
            // BERANDA keeps the bottom-nav back stack collapsed to a single entry and
            // lets saveState/restoreState preserve per-tab state, so Android back from
            // Beranda exits the app instead of walking tab history.
            popUpTo(RentzyDestination.BERANDA.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        // Tap empty space to dismiss the keyboard — the app-wide fallback for keypads with
        // no "Done"/return key (e.g. the phone numeric pad). This watches the down on the
        // Initial pass and the up on the Final pass WITHOUT consuming anything, so a tap that
        // a child handled (a button, or a text field's own tap/long-press selection + paste
        // toolbar) is left untouched; only a truly unhandled tap on empty space clears focus.
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val up = waitForUpOrCancellation(pass = PointerEventPass.Final)
                    if (up != null && !up.isConsumed) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                }
            },
        bottomBar = {
            if (showBottomBar) {
                RentzyBottomBar(
                    strings = strings,
                    isSelected = { destination ->
                        currentRoute?.hierarchy?.any { it.route == destination.route } == true
                    },
                    onSelect = switchTab,
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
            // Cross-fade on push/pop, applied on both platforms for parity.
            enterTransition = { fadeIn(animationSpec = tween(NAV_TRANSITION_MS)) },
            exitTransition = { fadeOut(animationSpec = tween(NAV_TRANSITION_MS)) },
            popEnterTransition = { fadeIn(animationSpec = tween(NAV_TRANSITION_MS)) },
            popExitTransition = { fadeOut(animationSpec = tween(NAV_TRANSITION_MS)) },
        ) {
            composable("splash") {
                SplashScreen(
                    onFinished = {
                        val next = if (settingsStore.onboardingCompleted.value) RentzyDestination.BERANDA.route else "onboarding"
                        navController.navigate(next) {
                            popUpTo("splash") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("onboarding") {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(RentzyDestination.BERANDA.route) {
                            popUpTo("onboarding") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(RentzyDestination.BERANDA.route) {
                HomeScreen(
                    onRecordPayment = { switchTab(RentzyDestination.TAGIHAN) },
                    onAddExpense = { switchTab(RentzyDestination.KEUANGAN) },
                    onNewBill = { navController.navigate("billForm?leaseId=0") },
                    onOpenBills = { switchTab(RentzyDestination.TAGIHAN) },
                    onAddProperty = { switchTab(RentzyDestination.PROPERTI) },
                )
            }
            composable(RentzyDestination.PROPERTI.route) {
                PropertyListScreen(
                    onOpenProperty = { id -> navController.navigate("propertyDetail/$id") },
                    onAddProperty = { navController.navigate("propertyForm?propertyId=0") },
                )
            }
            composable(RentzyDestination.TAGIHAN.route) {
                BillsListScreen(
                    onNewBill = { navController.navigate("billForm?leaseId=0") },
                )
            }
            composable(RentzyDestination.KEUANGAN.route) {
                FinanceScreen()
            }
            composable(RentzyDestination.LAINNYA.route) {
                SettingsScreen(onOpenTenants = { navController.navigate("tenants") })
            }

            // ---- Property detail / form (pushed, no bottom bar) ----
            composable(
                route = "propertyDetail/{propertyId}",
                arguments = listOf(navArgument("propertyId") { type = NavType.LongType }),
            ) { entry ->
                val propertyId = entry.arguments?.read { getLong("propertyId") } ?: 0L
                PropertyDetailScreen(
                    propertyId = propertyId,
                    onBack = { navController.popBackStack() },
                    onEditProperty = { id -> navController.navigate("propertyForm?propertyId=$id") },
                    onOpenUnit = { unitId -> navController.navigate("unitDetail/$unitId") },
                    onAddUnit = { pid -> navController.navigate("unitForm/$pid?unitId=0") },
                )
            }
            composable(
                route = "unitDetail/{unitId}",
                arguments = listOf(navArgument("unitId") { type = NavType.LongType }),
            ) { entry ->
                val unitId = entry.arguments?.read { getLong("unitId") } ?: 0L
                UnitDetailScreen(
                    unitId = unitId,
                    onBack = { navController.popBackStack() },
                    onNewBill = { leaseId -> navController.navigate("billForm?leaseId=$leaseId") },
                    onNewLease = { uId -> navController.navigate("leaseForm?unitId=$uId") },
                    onOpenTenant = { tId -> navController.navigate("tenantDetail/$tId") },
                )
            }
            composable(
                route = "propertyForm?propertyId={propertyId}",
                arguments = listOf(navArgument("propertyId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                val propertyId = entry.arguments?.read { getLong("propertyId") } ?: 0L
                PropertyFormScreen(
                    propertyId = propertyId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(
                route = "billForm?leaseId={leaseId}",
                arguments = listOf(navArgument("leaseId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                val leaseId = entry.arguments?.read { getLong("leaseId") } ?: 0L
                NewBillScreen(
                    leaseId = leaseId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(
                route = "unitForm/{propertyId}?unitId={unitId}",
                arguments = listOf(
                    navArgument("propertyId") { type = NavType.LongType },
                    navArgument("unitId") { type = NavType.LongType; defaultValue = 0L },
                ),
            ) { entry ->
                val propertyId = entry.arguments?.read { getLong("propertyId") } ?: 0L
                val unitId = entry.arguments?.read { getLong("unitId") } ?: 0L
                UnitFormScreen(
                    propertyId = propertyId,
                    unitId = unitId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            // ---- Tenants / lease (pushed, no bottom bar) ----
            composable("tenants") {
                TenantsListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTenant = { id -> navController.navigate("tenantDetail/$id") },
                    onNewLease = { navController.navigate("leaseForm?unitId=0") },
                )
            }
            composable(
                route = "tenantDetail/{tenantId}",
                arguments = listOf(navArgument("tenantId") { type = NavType.LongType }),
            ) { entry ->
                val tenantId = entry.arguments?.read { getLong("tenantId") } ?: 0L
                TenantDetailScreen(tenantId = tenantId, onBack = { navController.popBackStack() })
            }
            composable(
                route = "leaseForm?unitId={unitId}",
                arguments = listOf(navArgument("unitId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                val unitId = entry.arguments?.read { getLong("unitId") } ?: 0L
                LeaseFormScreen(
                    unitId = unitId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
        }
    }
}
