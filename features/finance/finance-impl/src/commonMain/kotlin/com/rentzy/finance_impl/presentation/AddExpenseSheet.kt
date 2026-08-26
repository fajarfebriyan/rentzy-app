package com.rentzy.finance_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.component.RentzyBottomSheet
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyDropdownField
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.ThousandsSeparatorTransformation
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.finance_api.model.ExpenseCategory
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseSheet(
    strings: FinanceStrings,
    onDismiss: () -> Unit,
    // 0 = add a new expense; otherwise edit the expense with this id.
    expenseId: Long = 0,
    // Bumped by the caller on every open so koinViewModel resolves a FRESH AddExpenseViewModel
    // instead of reusing a cached one whose saved=true would auto-dismiss the sheet immediately.
    openKey: Int = 0,
    viewModel: AddExpenseViewModel =
        koinViewModel(key = "expense-$expenseId-$openKey") { parametersOf(expenseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tokens = RentzyTheme.tokens

    LaunchedEffect(state.saved) { if (state.saved) onDismiss() }
    LaunchedEffect(state.deleted) { if (state.deleted) onDismiss() }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDelete,
            title = { Text(strings.deleteExpenseConfirmTitle) },
            text = { Text(strings.deleteExpenseConfirmBody) },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDelete) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDelete) { Text(strings.cancel) }
            },
        )
    }

    // Build property dropdown options: "All" (id null) + real properties.
    val allLabel = strings.allProperties
    val propertyLabels = listOf(allLabel) + state.propertyOptions.map { it.name }
    val propertyIds = listOf<Long?>(null) + state.propertyOptions.map { it.id }
    val selectedPropertyText = propertyLabels[propertyIds.indexOf(state.propertyId).coerceAtLeast(0)]

    RentzyBottomSheet(
        onDismiss = onDismiss,
        modifier = Modifier.padding(horizontal = 24.dp)
            .windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            if (state.isEditing) strings.editExpenseTitle else strings.addExpenseTitle,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            if (state.isEditing) strings.editExpenseSubtitle else strings.addExpenseSubtitle,
            color = tokens.mutedText,
            style = MaterialTheme.typography.bodyMedium,
        )

        RentzyLabeledField(
            label = strings.amountLabel,
            value = state.amountText,
            onValueChange = viewModel::onAmountChange,
            keyboardType = KeyboardType.Number,
            visualTransformation = ThousandsSeparatorTransformation(),
        )

        // Category chips
        Text(strings.categoryLabel, color = tokens.mutedText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpenseCategory.entries.forEach { cat ->
                val selected = !state.usingCustom && state.category == cat
                CategoryChip(strings.categoryLabel(cat), selected) { viewModel.onCategorySelect(cat) }
            }
            CategoryChip(strings.addCategory, state.usingCustom, outlined = true) {
                viewModel.onCustomCategoryChange(state.customCategory)
            }
        }
        if (state.usingCustom) {
            RentzyLabeledField(
                label = strings.categoryLabel,
                value = state.customCategory,
                onValueChange = viewModel::onCustomCategoryChange,
                placeholder = strings.customCategoryPlaceholder,
            )
        }

        RentzyDropdownField(
            label = strings.propertyLabel,
            selectedText = selectedPropertyText,
            options = propertyLabels,
            onSelect = { i -> viewModel.onPropertySelect(propertyIds[i]) },
        )

        RentzyButton(
            text = if (state.isEditing) strings.saveChanges else strings.saveExpense,
            onClick = viewModel::onSave,
            enabled = state.canSave,
        )

        if (state.isEditing) {
            TextButton(
                onClick = viewModel::onDeleteClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.deleteExpense, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, outlined: Boolean = false, onClick: () -> Unit) {
    val bg = when {
        selected -> MaterialTheme.colorScheme.primary
        outlined -> RentzyTheme.tokens.surfaceElevated
        else -> Color(0xFFF1F2F5)   // neutral chip fill (no `surface` design token)
    }
    val fg = if (selected) Color.White else RentzyTheme.tokens.mutedText
    Text(
        label,
        color = fg,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
    )
}
