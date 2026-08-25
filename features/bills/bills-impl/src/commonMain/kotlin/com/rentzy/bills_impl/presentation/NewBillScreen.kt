package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.bills_api.model.LeaseOption
import com.rentzy.design.component.RentzyDropdownField
import com.rentzy.design.component.RentzyFieldLabel
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.ThousandsSeparatorTransformation
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NewBillScreen(
    leaseId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    settingsStore: SettingsStore = koinInject(),
    viewModel: NewBillViewModel = koinViewModel { parametersOf(leaseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = strings.newBillTitle,
        onBack = onBack,
        actionLabel = strings.saveBill,
        onAction = viewModel::onSave,
        actionEnabled = state.canSave,
        modifier = modifier,
    ) {
        val selected: LeaseOption? = state.leaseOptions.firstOrNull { it.leaseId == state.leaseId }
        RentzyDropdownField(
            label = strings.fieldUnitLease,
            selectedText = selected?.let { "${it.tenant} · ${it.unit}" } ?: "",
            options = state.leaseOptions.map { "${it.tenant} · ${it.unit}" },
            onSelect = { index -> viewModel.onLeaseSelected(state.leaseOptions[index].leaseId) },
            placeholder = strings.selectLease,
        )

        RentzyLabeledField(
            label = strings.fieldDescription,
            value = state.description,
            onValueChange = viewModel::onDescriptionChange,
            placeholder = strings.newBill,
        )

        RentzyLabeledField(
            label = strings.fieldAmount,
            value = state.amountText,
            onValueChange = viewModel::onAmountChange,
            placeholder = "0",
            keyboardType = KeyboardType.Number,
            visualTransformation = ThousandsSeparatorTransformation(),
        )

        // Due date + period default in the VM (today / current month); shown read-only here.
        ReadOnlyField(strings.fieldDueDate, state.dueDate?.let { strings.shortDate(it) } ?: "")
        ReadOnlyField(strings.fieldPeriod, state.period?.let { strings.periodLabel(it) } ?: "")

        // Manual-bill note: every bill created here is a one-off (MANUAL) bill.
        Text(
            "${strings.manualBillToggle} · ${strings.manualBillHint}",
            style = MaterialTheme.typography.labelMedium,
            color = RentzyTheme.tokens.mutedText,
        )
    }
}

/** A read-only labeled display row mirroring [RentzyLabeledField]'s styling, for
 *  VM-defaulted values (due date / period) that have no picker yet. */
@Composable
private fun ReadOnlyField(label: String, value: String) {
    val tokens = RentzyTheme.tokens
    Column(Modifier.fillMaxWidth()) {
        RentzyFieldLabel(label)
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(tokens.tileShape)
                .border(BorderStroke(1.5.dp, tokens.hairline), tokens.tileShape)
                .background(tokens.surfaceElevated)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
