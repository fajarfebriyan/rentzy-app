package com.rentzy.home_impl.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyBillRow
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyCompactStat
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyOccupancyDonut
import com.rentzy.design.component.RentzyQuickAction
import com.rentzy.design.component.RentzySectionHeader
import com.rentzy.design.component.RentzyStatCard
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.home_api.model.BillUrgency
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill
import com.rentzy.home_impl.generated.resources.Res
import com.rentzy.home_impl.generated.resources.home_action_add_expense
import com.rentzy.home_impl.generated.resources.home_action_new_bill
import com.rentzy.home_impl.generated.resources.home_action_record_payment
import com.rentzy.home_impl.generated.resources.home_arrears
import com.rentzy.home_impl.generated.resources.home_arrears_count
import com.rentzy.home_impl.generated.resources.home_bills_empty
import com.rentzy.home_impl.generated.resources.home_due_on
import com.rentzy.home_impl.generated.resources.home_empty_body
import com.rentzy.home_impl.generated.resources.home_empty_cta
import com.rentzy.home_impl.generated.resources.home_empty_title
import com.rentzy.home_impl.generated.resources.home_error_title
import com.rentzy.home_impl.generated.resources.home_greeting
import com.rentzy.home_impl.generated.resources.home_income_this_month
import com.rentzy.home_impl.generated.resources.home_occupancy
import com.rentzy.home_impl.generated.resources.home_occupancy_units
import com.rentzy.home_impl.generated.resources.home_see_all
import com.rentzy.home_impl.generated.resources.home_trend_vs_prev
import com.rentzy.home_impl.generated.resources.home_upcoming_bills
import com.rentzy.home_impl.generated.resources.home_vs_last_month
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onRecordPayment: () -> Unit = {},
    onAddExpense: () -> Unit = {},
    onNewBill: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onAddProperty: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()

    when (val summary = state.summary) {
        Resource.Uninitialized, Resource.Loading -> RentzyLoading(modifier.fillMaxSize())
        is Resource.Error -> RentzyEmptyState(
            title = stringResource(Res.string.home_error_title),
            message = summary.throwable.message,
            modifier = modifier.fillMaxSize(),
        )
        Resource.Empty -> EmptyDashboard(onAddProperty, modifier)
        is Resource.Success ->
            if (summary.data.totalUnits == 0) {
                EmptyDashboard(onAddProperty, modifier)
            } else {
                DashboardContent(
                    summary = summary.data,
                    upcoming = state.upcomingBills,
                    currencyCode = currency,
                    onRecordPayment = onRecordPayment,
                    onAddExpense = onAddExpense,
                    onNewBill = onNewBill,
                    onOpenBills = onOpenBills,
                    modifier = modifier,
                )
            }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    upcoming: Resource<List<UpcomingBill>>,
    currencyCode: String,
    onRecordPayment: () -> Unit,
    onAddExpense: () -> Unit,
    onNewBill: () -> Unit,
    onOpenBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = RentzyTheme.tokens
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        RentzyGradientHeader {
            // TODO: real landlord name from settings/profile.
            Text(
                stringResource(Res.string.home_greeting, "Pak Hendra"),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        }
        Column(
            modifier = Modifier.offset(y = (-40).dp).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val trendPct = summary.incomeTrendRatio?.let { (it * 100).roundToInt() }
            RentzyStatCard(
                label = stringResource(Res.string.home_income_this_month),
                value = formatCurrency(summary.totalIncomeThisMonth, currencyCode),
                trend = trendPct?.let {
                    stringResource(
                        Res.string.home_trend_vs_prev,
                        it.toString(),
                        stringResource(Res.string.home_vs_last_month),
                    )
                },
                trendPositive = (summary.incomeTrendRatio ?: 0f) >= 0f,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RentzyCompactStat(
                    label = stringResource(Res.string.home_arrears),
                    value = formatCurrency(summary.totalOutstanding, currencyCode),
                    subtitle = stringResource(Res.string.home_arrears_count, summary.overdueBillCount),
                    valueColor = tokens.danger,
                    modifier = Modifier.weight(1f),
                )
                OccupancyCard(summary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RentzyQuickAction(
                    icon = RentzyIcons.Card,
                    label = stringResource(Res.string.home_action_record_payment),
                    onClick = onRecordPayment,
                    iconTint = tokens.success,
                    iconBackground = tokens.successContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = RentzyIcons.Folder,
                    label = stringResource(Res.string.home_action_add_expense),
                    onClick = onAddExpense,
                    iconTint = tokens.danger,
                    iconBackground = tokens.dangerContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = RentzyIcons.Plus,
                    label = stringResource(Res.string.home_action_new_bill),
                    onClick = onNewBill,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBackground = tokens.brandContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            RentzySectionHeader(
                title = stringResource(Res.string.home_upcoming_bills),
                actionLabel = stringResource(Res.string.home_see_all),
                onAction = onOpenBills,
            )
            UpcomingBillsList(upcoming, currencyCode, onOpenBills)
        }
    }
}

@Composable
private fun OccupancyCard(summary: DashboardSummary, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RentzyOccupancyDonut(ratio = summary.occupancyRatio)
            Column {
                Text(
                    stringResource(Res.string.home_occupancy),
                    style = MaterialTheme.typography.labelMedium,
                    color = RentzyTheme.tokens.mutedText,
                )
                Text(
                    stringResource(Res.string.home_occupancy_units, summary.occupiedUnits, summary.totalUnits),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun UpcomingBillsList(
    upcoming: Resource<List<UpcomingBill>>,
    currencyCode: String,
    onOpen: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    when (upcoming) {
        is Resource.Success -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            upcoming.data.forEach { bill ->
                val accent = when (bill.urgency) {
                    BillUrgency.LATE -> tokens.danger
                    BillUrgency.DUE_SOON -> MaterialTheme.colorScheme.primary
                    BillUrgency.UPCOMING -> tokens.success
                }
                RentzyBillRow(
                    tenant = bill.tenantName,
                    unit = bill.unitLabel,
                    amount = formatCurrency(bill.amount, currencyCode),
                    due = stringResource(Res.string.home_due_on, bill.dueDate.toString()),
                    accent = accent,
                    onClick = onOpen,
                )
            }
        }
        Resource.Empty -> Text(
            stringResource(Res.string.home_bills_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.faintText,
        )
        else -> Unit // Loading/Error: header still shown, list area stays quiet.
    }
}

@Composable
private fun EmptyDashboard(onAddProperty: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            stringResource(Res.string.home_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = RentzyTheme.tokens.mutedText,
            modifier = Modifier.padding(top = 10.dp),
        )
        Box(Modifier.padding(top = 24.dp)) {
            RentzyButton(
                text = stringResource(Res.string.home_empty_cta),
                onClick = onAddProperty,
            )
        }
    }
}
