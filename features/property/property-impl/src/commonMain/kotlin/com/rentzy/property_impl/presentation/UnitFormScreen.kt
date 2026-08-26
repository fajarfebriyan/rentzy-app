package com.rentzy.property_impl.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.design.component.RentzyDropdownField
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.ThousandsSeparatorTransformation
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun UnitFormScreen(
    propertyId: Long,
    unitId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: UnitFormViewModel = koinViewModel { parametersOf(UnitFormViewModel.Args(propertyId, unitId)) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = PropertyStrings(language)

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = if (state.isEditing) strings.editUnit else strings.newUnit,
        onBack = onBack,
        actionLabel = strings.save,
        onAction = viewModel::onSave,
        actionEnabled = state.canSave,
        modifier = modifier,
    ) {
        RentzyLabeledField(strings.fieldUnitLabel, state.label, viewModel::onLabelChange)

        RentzyDropdownField(
            label = strings.fieldRentalType,
            selectedText = state.selectedTypeName,
            options = state.rentalTypes.map { it.name },
            onSelect = { index -> viewModel.onRentalTypeSelected(state.rentalTypes[index].id) },
            placeholder = strings.selectType,
            extraActionLabel = strings.addType,
            onExtraAction = viewModel::onAddTypeClicked,
        )

        RentzyLabeledField(
            label = strings.fieldBaseRent,
            value = state.rentText,
            onValueChange = viewModel::onRentChange,
            placeholder = "0",
            keyboardType = KeyboardType.Number,
            visualTransformation = ThousandsSeparatorTransformation(),
        )

        if (state.isEditing) {
            Text(
                strings.editRentNote,
                style = MaterialTheme.typography.bodySmall,
                color = RentzyTheme.tokens.mutedText,
            )
        }

        val periods = listOf(BillingPeriod.MONTHLY, BillingPeriod.YEARLY, BillingPeriod.CUSTOM)
        RentzyDropdownField(
            label = strings.fieldBillingPeriod,
            selectedText = strings.billingPeriodLabel(state.billingPeriod),
            options = periods.map { strings.billingPeriodLabel(it) },
            onSelect = { index -> viewModel.onBillingPeriodSelected(periods[index]) },
        )
    }

    if (state.showAddTypeDialog) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissAddType,
            title = { Text(strings.newTypeTitle) },
            text = {
                RentzyLabeledField(
                    label = strings.fieldRentalType,
                    value = state.newTypeName,
                    onValueChange = viewModel::onNewTypeNameChange,
                    placeholder = strings.typeNamePlaceholder,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmAddType, enabled = state.newTypeName.isNotBlank()) {
                    Text(strings.add)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::onDismissAddType) { Text(strings.cancel) } },
        )
    }
}
