package com.rentzy.property_impl.presentation

import com.rentzy.ads.AdBanner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzySecondaryButton
import com.rentzy.design.component.RentzyStatusChip
import com.rentzy.design.component.RentzyWhatsAppButton
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.design.theme.RentzyTokens
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.ktutil.share.WhatsAppLink
import com.rentzy.localstorage.SettingsStore
import com.rentzy.property_api.model.BillHistoryItem
import com.rentzy.property_api.model.UnitDetail
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun UnitDetailScreen(
    unitId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onNewBill: (Long) -> Unit = {},
    onNewLease: (Long) -> Unit = {},
    onOpenTenant: (Long) -> Unit = {},
    onEditUnit: (unitId: Long, propertyId: Long) -> Unit = { _, _ -> },
    settingsStore: SettingsStore = koinInject(),
    viewModel: UnitDetailViewModel = koinViewModel { parametersOf(unitId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = PropertyStrings(language)

    // Reload when this screen is revealed again (e.g. popping back after adding a lease or
    // bill) so the unit's tenant/bill state reflects the change instead of staying stale.
    LaunchedEffect(Unit) { viewModel.load() }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(RentzyIcons.ChevronLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            val unit = (state.detail as? Resource.Success)?.data?.unit
            Text(
                unit?.label.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            if (unit != null) {
                IconButton(onClick = { onEditUnit(unit.id, unit.propertyId) }) {
                    Icon(RentzyIcons.Pencil, contentDescription = strings.editUnit, tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        when (val detail = state.detail) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            is Resource.Error, Resource.Empty -> Box(Modifier.fillMaxSize())
            is Resource.Success -> UnitDetailBody(
                detail = detail.data,
                currencyCode = currency,
                strings = strings,
                onNewBill = onNewBill,
                onEndLease = viewModel::endLease,
                onNewLease = onNewLease,
                onOpenTenant = onOpenTenant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun UnitDetailBody(
    detail: UnitDetail,
    currencyCode: String,
    strings: PropertyStrings,
    onNewBill: (Long) -> Unit,
    onEndLease: (Long) -> Unit,
    onNewLease: (Long) -> Unit,
    onOpenTenant: (Long) -> Unit,
    modifier: Modifier,
) {
    val tokens = RentzyTheme.tokens
    val occupied = detail.unit.status == UnitStatus.OCCUPIED
    var showEndConfirm by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

        // Rent card
        Column(Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    val sub = listOfNotNull(detail.propertyName.ifBlank { null }, detail.rentalTypeName).joinToString(" · ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = tokens.mutedText)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(formatCurrency(detail.unit.baseRentAmount, currencyCode), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(strings.rentSuffix(detail.unit.billingPeriod), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = tokens.faintText)
                    }
                }
                RentzyStatusChip(
                    text = if (occupied) strings.occupied else strings.vacant,
                    containerColor = if (occupied) tokens.successContainer else tokens.hairline,
                    contentColor = if (occupied) tokens.success else tokens.mutedText,
                )
            }
        }

        // Current tenant
        SectionLabel(strings.currentTenant)
        val tenant = detail.tenant
        if (tenant != null) {
            val uriHandler = LocalUriHandler.current
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(tokens.surfaceElevated)
                    .clickable { detail.tenantId?.let(onOpenTenant) }
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(tokens.accentContainer), contentAlignment = Alignment.Center) {
                    Text(initials(tenant.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tokens.accent)
                }
                Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                    Text(tenant.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(tenant.phone, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
                RentzyWhatsAppButton(onClick = { uriHandler.openUri(WhatsAppLink.build(tenant.phone, "")) })
            }
        } else {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tokens.surfaceElevated).padding(18.dp)) {
                Text(strings.noTenant, style = MaterialTheme.typography.bodyMedium, color = tokens.faintText)
            }
        }

        // Lease terms
        val lease = detail.lease
        if (lease != null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tokens.surfaceElevated).padding(horizontal = 16.dp, vertical = 4.dp)) {
                TermRow(strings.billPeriodLabel, strings.billingPeriodWithDueDay(lease.billingPeriod, lease.dueDayOfPeriod), divider = true)
                TermRow(strings.leaseStart, strings.shortDate(lease.startDate), divider = true)
                TermRow(strings.deposit, formatCurrency(lease.depositAmount, currencyCode), divider = false)
            }
        }

        // Ad mid-page, away from the action buttons at the end of the page.
        AdBanner()

        // Bill history
        SectionLabel(strings.billHistory)
        if (detail.bills.isEmpty()) {
            Text(strings.billsEmpty, style = MaterialTheme.typography.bodyMedium, color = tokens.faintText)
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tokens.surfaceElevated)) {
                detail.bills.forEachIndexed { i, bill ->
                    BillHistoryRow(bill, strings, divider = i < detail.bills.lastIndex)
                }
            }
        }

        // Actions
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (lease != null) {
                RentzySecondaryButton(text = strings.endLease, onClick = { showEndConfirm = true }, modifier = Modifier.weight(1f))
                RentzyButton(
                    text = strings.addBill,
                    onClick = { detail.activeLeaseId?.let(onNewBill) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                RentzyButton(text = strings.newLease, onClick = { onNewLease(detail.unit.id) }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showEndConfirm) {
        val activeLeaseId = detail.activeLeaseId
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text(strings.endLeaseConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.endLeaseConfirmBody) },
            confirmButton = {
                TextButton(onClick = {
                    showEndConfirm = false
                    if (activeLeaseId != null) onEndLease(activeLeaseId)
                }) { Text(strings.endLease) }
            },
            dismissButton = { TextButton(onClick = { showEndConfirm = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.faintText)
}

@Composable
private fun TermRow(label: String, value: String, divider: Boolean) {
    val tokens = RentzyTheme.tokens
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
    }
}

@Composable
private fun BillHistoryRow(bill: BillHistoryItem, strings: PropertyStrings, divider: Boolean) {
    val tokens = RentzyTheme.tokens
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(strings.billPeriod(bill.periodStart), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                val paidDate = bill.paidDate
                val sub = if (bill.status == BillStatus.PAID && paidDate != null) strings.paidOn(paidDate) else strings.dueOn(bill.dueDate)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
            val (bg, fg) = billStatusColors(bill.status, tokens)
            RentzyStatusChip(text = strings.statusLabel(bill.status), containerColor = bg, contentColor = fg)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
    }
}

private fun initials(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

// PARTIAL has no dedicated token; use the design's amber (#FEF3C7 / #B45309). Others map to tokens.
private fun billStatusColors(status: BillStatus, tokens: RentzyTokens): Pair<Color, Color> = when (status) {
    BillStatus.PAID -> tokens.successContainer to tokens.success
    BillStatus.LATE -> tokens.dangerContainer to tokens.danger
    BillStatus.PARTIAL -> Color(0xFFFEF3C7) to Color(0xFFB45309)
    BillStatus.UNPAID -> tokens.hairline to tokens.mutedText
}
