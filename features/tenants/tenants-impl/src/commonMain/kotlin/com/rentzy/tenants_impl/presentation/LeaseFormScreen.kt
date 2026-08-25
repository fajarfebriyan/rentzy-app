package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.design.component.RentzyDropdownField
import com.rentzy.design.component.RentzyFieldLabel
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.ThousandsSeparatorTransformation
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Instant

@Composable
fun LeaseFormScreen(
    unitId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: LeaseFormViewModel = koinViewModel { parametersOf(unitId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val tokens = RentzyTheme.tokens
    var showAddTenant by remember { mutableStateOf(false) }
    // Bumped on every "+ Baru" tap so TenantFormSheet's koinViewModel gets a fresh instance
    // instead of a cached one carrying a stale savedTenantId from a previous add.
    var addNonce by remember { mutableStateOf(0) }

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = strings.newLeaseTitle,
        onBack = onBack,
        actionLabel = strings.createLease,
        onAction = viewModel::onSave,
        actionEnabled = state.canSave,
        modifier = modifier,
    ) {
        val unitLabels = state.unitOptions.map { it.label }
        val selectedUnitLabel = state.unitOptions.firstOrNull { it.unitId == state.unitId }?.label ?: ""
        RentzyDropdownField(
            label = strings.fieldUnit,
            selectedText = selectedUnitLabel,
            options = unitLabels,
            onSelect = { i -> viewModel.onUnitSelected(state.unitOptions[i].unitId) },
            placeholder = strings.selectUnit,
        )

        val tenantNames = state.tenantOptions.map { it.name }
        val selectedTenantName = state.tenantOptions.firstOrNull { it.tenantId == state.tenantId }?.name ?: ""
        RentzyDropdownField(
            label = strings.fieldTenant,
            selectedText = selectedTenantName,
            options = tenantNames,
            onSelect = { i -> viewModel.onTenantSelected(state.tenantOptions[i].tenantId) },
            placeholder = strings.selectTenant,
            extraActionLabel = strings.addNew,
            onExtraAction = { addNonce++; showAddTenant = true },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RentzyLabeledField(strings.fieldRent, state.rentText, viewModel::onRentChange, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number, visualTransformation = ThousandsSeparatorTransformation())
            RentzyDropdownField(
                label = strings.fieldPeriod,
                selectedText = strings.periodLabel(state.period),
                options = BillingPeriod.entries.map { strings.periodLabel(it) },
                onSelect = { i -> viewModel.onPeriodChange(BillingPeriod.entries[i]) },
                modifier = Modifier.width(140.dp),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RentzyLabeledField(strings.fieldDueDay, state.dueDay.toString(), { v -> v.toIntOrNull()?.let(viewModel::onDueDayChange) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
            RentzyLabeledField(strings.fieldDeposit, state.depositText, viewModel::onDepositChange, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number, visualTransformation = ThousandsSeparatorTransformation())
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LeaseDateField(
                label = strings.fieldStart,
                date = state.startDate,
                placeholder = "",
                displayText = strings::shortDate,
                onDateSelected = { d -> d?.let(viewModel::onStartChange) },
                confirmLabel = strings.dateConfirm,
                cancelLabel = strings.cancel,
                modifier = Modifier.weight(1f),
            )
            LeaseDateField(
                label = strings.fieldEnd,
                date = state.endDate,
                placeholder = strings.optional,
                displayText = strings::shortDate,
                onDateSelected = viewModel::onEndChange,
                confirmLabel = strings.dateConfirm,
                cancelLabel = strings.cancel,
                clearable = true,
                modifier = Modifier.weight(1f),
            )
        }

        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tokens.accentContainer).padding(14.dp)) {
            Text(strings.leaseInfo, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showAddTenant) {
        TenantFormSheet(
            tenantId = 0,
            openKey = addNonce,
            onDismiss = { showAddTenant = false },
            onSaved = { id -> showAddTenant = false; viewModel.onTenantSelected(id) },
        )
    }
}

/** A tappable field matching [RentzyLabeledField]'s chrome that opens a Material date picker.
 *  [clearable] shows a small close affordance once a date is set (used for the optional END date). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeaseDateField(
    label: String,
    date: LocalDate?,
    placeholder: String,
    displayText: (LocalDate) -> String,
    onDateSelected: (LocalDate?) -> Unit,
    confirmLabel: String,
    cancelLabel: String,
    modifier: Modifier = Modifier,
    clearable: Boolean = false,
) {
    val tokens = RentzyTheme.tokens
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier) {
        RentzyFieldLabel(label)
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(tokens.tileShape)
                .border(BorderStroke(1.5.dp, tokens.hairline), tokens.tileShape)
                .background(tokens.surfaceElevated)
                .clickable { showPicker = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = date?.let(displayText) ?: placeholder,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (date == null) FontWeight.Medium else FontWeight.Bold,
                color = if (date == null) tokens.faintText else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (clearable && date != null) {
                Icon(
                    RentzyIcons.Close,
                    contentDescription = null,
                    tint = tokens.faintText,
                    modifier = Modifier.size(16.dp).clickable { onDateSelected(null) },
                )
            }
        }
    }

    if (showPicker) {
        val initialMillis = date?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
                        onDateSelected(selected)
                    }
                    showPicker = false
                }) { Text(confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(cancelLabel) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
