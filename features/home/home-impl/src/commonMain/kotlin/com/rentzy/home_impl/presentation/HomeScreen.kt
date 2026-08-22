package com.rentzy.home_impl.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyLoading
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()

    when (val summary = state.summary) {
        Resource.Uninitialized, Resource.Loading -> RentzyLoading(modifier.fillMaxSize())
        Resource.Empty -> RentzyEmptyState("Nothing here yet", modifier = modifier.fillMaxSize())
        is Resource.Error -> RentzyEmptyState(
            title = "Couldn't load dashboard",
            message = summary.throwable.message,
            modifier = modifier.fillMaxSize(),
        )
        is Resource.Success -> DashboardContent(summary.data, currency, modifier)
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard("Income this month", formatCurrency(summary.totalIncomeThisMonth, currencyCode))
        StatCard("Net this month", formatCurrency(summary.netThisMonth, currencyCode))
        StatCard("Outstanding / arrears", formatCurrency(summary.totalOutstanding, currencyCode))
        StatCard("Occupancy", "${summary.occupiedUnits} / ${summary.totalUnits} units")
        StatCard("Bills due soon", summary.upcomingDueCount.toString())
        StatCard("Contracts expiring soon", summary.expiringContractsCount.toString())
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
