package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyFilterChips
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyWhatsAppButton
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.ktutil.share.WhatsAppLink
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Amber used for the PARTIAL status accent (matches Property's bill-status palette;
 *  the design system has no `warning` token). */
private val BillWarning = Color(0xFFB45309)

@Composable
fun BillsListScreen(
    modifier: Modifier = Modifier,
    onNewBill: () -> Unit = {},
    viewModel: BillsListViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val ownerName by settingsStore.ownerName.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)
    val tokens = RentzyTheme.tokens
    val uriHandler = LocalUriHandler.current

    var payingBill by remember { mutableStateOf<BillListItem?>(null) }
    var deletingBill by remember { mutableStateOf<BillListItem?>(null) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxWidth().background(tokens.surfaceElevated)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary).clickable(onClick = onNewBill),
                    contentAlignment = Alignment.Center,
                ) { Icon(RentzyIcons.Plus, strings.newBill, tint = Color.White, modifier = Modifier.size(22.dp)) }
            }
            Spacer(Modifier.height(14.dp))
            RentzyFilterChips(
                options = BillFilter.entries.map { strings.filterLabel(it) },
                selectedIndex = BillFilter.entries.indexOf(state.filter),
                onSelect = { i -> viewModel.onFilterChange(BillFilter.entries[i]) },
            )
        }

        when (val items = state.items) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(strings.emptyTitle, strings.emptyBody, Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(strings.errorTitle, items.throwable.message, Modifier.fillMaxSize())
            is Resource.Success -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.visible, key = { it.id }) { bill ->
                    BillCard(
                        bill = bill,
                        strings = strings,
                        currency = currency,
                        onRecord = { payingBill = bill },
                        onLongPress = { deletingBill = bill },
                        onWhatsApp = {
                            val msg = strings.billMessage(
                                tenant = bill.tenant,
                                period = bill.periodStart,
                                amount = formatCurrency(bill.remaining, currency),
                                owner = ownerName.ifBlank { strings.defaultOwner },
                                property = bill.propertyName,
                            )
                            uriHandler.openUri(WhatsAppLink.build(bill.phone, msg))
                        },
                    )
                }
            }
        }
    }

    payingBill?.let { bill ->
        RecordPaymentSheet(
            billId = bill.id,
            tenant = bill.tenant,
            unit = bill.unit,
            periodStart = bill.periodStart,
            onDismiss = { payingBill = null },
        )
    }

    deletingBill?.let { bill ->
        AlertDialog(
            onDismissRequest = { deletingBill = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDeleteBill(bill.id)
                    deletingBill = null
                }) { Text(strings.delete, color = tokens.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deletingBill = null }) { Text(strings.cancel) } },
            title = { Text(strings.deleteBillTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteBillBody) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BillCard(
    bill: BillListItem,
    strings: BillsStrings,
    currency: String,
    onRecord: () -> Unit,
    onLongPress: () -> Unit,
    onWhatsApp: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    val accent = when (bill.status) {
        BillStatus.LATE -> tokens.danger
        BillStatus.PARTIAL -> BillWarning
        BillStatus.PAID -> tokens.success
        BillStatus.UNPAID -> MaterialTheme.colorScheme.primary
    }
    Column(
        Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated)
            .combinedClickable(onClick = {}, onLongClick = onLongPress).padding(15.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(bill.tenant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    bill.description ?: "${bill.unit} · ${strings.periodLabel(bill.periodStart)}",
                    style = MaterialTheme.typography.bodySmall, color = tokens.mutedText,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatCurrency(bill.amount, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.statusLabel(bill.status),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, color = accent,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(strings.dueOn(bill.dueDate), style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
        if (bill.actionable) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(11.dp))
                        .background(tokens.brandContainer).clickable(onClick = onRecord),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        strings.recordPayment,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                RentzyWhatsAppButton(onClick = onWhatsApp)
            }
        }
    }
}
