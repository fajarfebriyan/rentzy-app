package com.rentzy.home_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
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
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val ownerName by settingsStore.ownerName.collectAsStateWithLifecycle()
    val strings = HomeStrings(language)

    // Re-load whenever Beranda (re)enters composition — e.g. after adding a
    // property on the Properties tab and switching back.
    LaunchedEffect(Unit) { viewModel.refresh() }

    when (val summary = state.summary) {
        Resource.Uninitialized, Resource.Loading -> RentzyLoading(modifier.fillMaxSize())
        is Resource.Error -> RentzyEmptyState(
            title = strings.errorTitle,
            message = summary.throwable.message,
            modifier = modifier.fillMaxSize(),
        )
        Resource.Empty -> EmptyDashboard(strings, onAddProperty, modifier)
        is Resource.Success ->
            if (summary.data.isEmpty) {
                EmptyDashboard(strings, onAddProperty, modifier)
            } else {
                DashboardContent(
                    summary = summary.data,
                    upcoming = state.upcomingBills,
                    currencyCode = currency,
                    ownerName = ownerName,
                    strings = strings,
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
    ownerName: String,
    strings: HomeStrings,
    onRecordPayment: () -> Unit,
    onAddExpense: () -> Unit,
    onNewBill: () -> Unit,
    onOpenBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = RentzyTheme.tokens
    @OptIn(ExperimentalTime::class)
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        RentzyGradientHeader {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        strings.greeting(ownerName.ifBlank { strings.ownerFallback }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Text(
                        strings.monthYear(today.year, today.monthNumber),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RentzyIcons.Bell, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(Modifier.height(36.dp))
        }
        Column(
            modifier = Modifier.offset(y = (-40).dp).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val trendPct = summary.incomeTrendRatio?.let { (it * 100).roundToInt() }
            RentzyStatCard(
                label = strings.incomeThisMonth,
                value = formatCurrency(summary.totalIncomeThisMonth, currencyCode),
                trend = trendPct?.let { strings.trend(it) },
                trendPositive = (summary.incomeTrendRatio ?: 0f) >= 0f,
            )
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RentzyCompactStat(
                    label = strings.arrears,
                    value = formatCurrency(summary.overdueAmount, currencyCode),
                    subtitle = strings.arrearsCount(summary.overdueBillCount),
                    valueColor = tokens.danger,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                OccupancyCard(summary, strings, Modifier.weight(1f).fillMaxHeight())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RentzyQuickAction(
                    icon = RentzyIcons.Card,
                    label = strings.actionRecordPayment,
                    onClick = onRecordPayment,
                    iconTint = tokens.success,
                    iconBackground = tokens.successContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = RentzyIcons.Folder,
                    label = strings.actionAddExpense,
                    onClick = onAddExpense,
                    iconTint = tokens.danger,
                    iconBackground = tokens.dangerContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = RentzyIcons.Plus,
                    label = strings.actionNewBill,
                    onClick = onNewBill,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBackground = tokens.brandContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            RentzySectionHeader(
                title = strings.upcomingBills,
                actionLabel = strings.seeAll,
                onAction = onOpenBills,
            )
            UpcomingBillsList(upcoming, currencyCode, strings, onOpenBills)
        }
    }
}

@Composable
private fun OccupancyCard(summary: DashboardSummary, strings: HomeStrings, modifier: Modifier) {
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
                    strings.occupancy,
                    style = MaterialTheme.typography.labelMedium,
                    color = RentzyTheme.tokens.mutedText,
                )
                Text(
                    strings.occupancyUnits(summary.occupiedUnits, summary.totalUnits),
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
    strings: HomeStrings,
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
                    due = strings.dueOn(bill.dueDate.toString()),
                    accent = accent,
                    onClick = onOpen,
                )
            }
        }
        Resource.Empty -> Text(
            strings.billsEmpty,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.faintText,
        )
        else -> Unit // Loading/Error: header still shown, list area stays quiet.
    }
}

@Composable
private fun EmptyDashboard(strings: HomeStrings, onAddProperty: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = RentzyTheme.tokens
    Column(modifier = modifier.fillMaxSize()) {
        RentzyGradientHeader {
            Text(
                strings.homeTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .size(150.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(tokens.emptyIllustrationBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    RentzyIcons.Building,
                    contentDescription = null,
                    tint = tokens.emptyIllustrationFg,
                    modifier = Modifier.size(76.dp),
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                strings.emptyTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Text(
                strings.emptyBody,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.mutedText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Spacer(Modifier.height(28.dp))
            RentzyButton(
                text = strings.emptyCta,
                onClick = onAddProperty,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
