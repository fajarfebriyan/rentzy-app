package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.ThousandsSeparatorTransformation
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import kotlinx.datetime.LocalDate
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Amber used for the remaining-after amount (matches Property's PARTIAL palette;
 *  the design system has no `warning` token). */
private val BillWarning = Color(0xFFB45309)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    billId: Long,
    tenant: String,
    unit: String,
    periodStart: LocalDate,
    onDismiss: () -> Unit,
    settingsStore: SettingsStore = koinInject(),
    viewModel: RecordPaymentViewModel = koinViewModel { parametersOf(billId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)
    val tokens = RentzyTheme.tokens
    // Open fully expanded (no half-height state) so the Save button is never clipped.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state.saved) { if (state.saved) onDismiss() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
        ) {
            Text(strings.recordPaymentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                strings.billSubtitle(tenant, unit, periodStart),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.mutedText,
            )
            Spacer(Modifier.height(16.dp))

            // Amount summary card
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.brandContainer).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(strings.amountPaid, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    formatCurrency(state.amount, currency),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                state.target?.let {
                    Text(
                        strings.remainingOf(formatCurrency(it.remaining, currency)),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // Amount input
            RentzyLabeledField(
                label = strings.amountPaid,
                value = state.amountText,
                onValueChange = viewModel::onAmountChange,
                placeholder = "0",
                keyboardType = KeyboardType.Number,
                visualTransformation = ThousandsSeparatorTransformation(),
            )
            Spacer(Modifier.height(12.dp))

            // Method chips
            Text(strings.methodLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tokens.faintText)
            Spacer(Modifier.height(7.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { m ->
                    val selected = state.method == m
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else tokens.hairline)
                            .clickable { viewModel.onMethodChange(m) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            strings.methodLabel(m),
                            color = if (selected) Color.White else tokens.mutedText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            state.target?.let {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.background).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(strings.remainingAfter, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
                    Text(
                        formatCurrency(state.remainingAfter, currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BillWarning,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (state.canSave) MaterialTheme.colorScheme.primary else tokens.hairline)
                    .clickable(enabled = state.canSave) { viewModel.onSave() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    strings.savePayment,
                    color = if (state.canSave) Color.White else tokens.mutedText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
