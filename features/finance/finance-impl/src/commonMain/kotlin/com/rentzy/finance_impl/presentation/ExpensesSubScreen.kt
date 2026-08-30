package com.rentzy.finance_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExpensesSubScreen(
    strings: FinanceStrings,
    modifier: Modifier = Modifier,
    viewModel: ExpensesViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val tokens = RentzyTheme.tokens
    var showSheet by remember { mutableStateOf(false) }
    // The expense being edited (0 = adding a new one).
    var editingId by remember { mutableStateOf(0L) }
    // Bumped on every open so the sheet gets a fresh ViewModel each time.
    var addNonce by remember { mutableStateOf(0) }

    Column(modifier.fillMaxSize()) {
        // Month navigator + total card
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MonthNavigator(
                label = strings.monthYear(state.month),
                canGoNext = !state.atCurrentMonth,
                onPrev = viewModel::showPreviousMonth,
                onNext = viewModel::showNextMonth,
            )
            Box(
                Modifier.fillMaxWidth().clip(tokens.cardShape).background(Color(0xFFFEE2E2)).padding(15.dp),
            ) {
                Column {
                    Text(strings.totalThisMonth(state.month), color = Color(0xFFB42318), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                    Text(formatCurrency(state.monthTotal, currency), color = Color(0xFFDC2626), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val items = state.items) {
                Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
                Resource.Empty -> RentzyEmptyState(strings.emptyTitle, strings.emptyBody, Modifier.fillMaxSize())
                is Resource.Error -> RentzyEmptyState(strings.errorTitle, items.throwable.message, Modifier.fillMaxSize())
                is Resource.Success -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items.data, key = { it.id }) { e ->
                        ExpenseRow(e, strings, currency, onClick = {
                            editingId = e.id; addNonce++; showSheet = true
                        })
                    }
                }
            }
        }

        // + Tambah pengeluaran
        Box(
            Modifier.fillMaxWidth().padding(18.dp).height(52.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable { editingId = 0L; addNonce++; showSheet = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(strings.addExpense, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showSheet) {
        AddExpenseSheet(
            strings = strings,
            expenseId = editingId,
            openKey = addNonce,
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun MonthNavigator(
    label: String,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ArrowButton("‹", enabled = true, onClick = onPrev)
        Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        ArrowButton("›", enabled = canGoNext, onClick = onNext)
    }
}

@Composable
private fun ArrowButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            glyph,
            color = if (enabled) MaterialTheme.colorScheme.primary else tokens.faintText,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun ExpenseRow(item: ExpenseListItem, strings: FinanceStrings, currency: String, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    val label = strings.categoryLabel(item)
    Row(
        Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFFFE4EC)),
            contentAlignment = Alignment.Center,
        ) {
            Text(label.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            item.propertyName?.let {
                Text(it, color = tokens.mutedText, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("− " + formatCurrency(item.amount, currency), color = Color(0xFFDC2626), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
    }
}
