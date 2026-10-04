package com.rentzy.finance_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.finance_api.model.CategoryBreakdown
import com.rentzy.finance_api.model.ReportSummary
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReportsSubScreen(
    strings: FinanceStrings,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val tokens = RentzyTheme.tokens

    // The Report VM is retained across Expenses<->Report tab switches, so recompute each time
    // this tab is reopened to pick up expenses added while it was hidden.
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Filters: month stepper + property dropdown
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            StepperPill("‹", onClick = viewModel::onPrevMonth)
            Text(strings.monthYear(state.range), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            StepperPill("›", onClick = viewModel::onNextMonth)
        }
        PropertyFilterRow(strings, state) { viewModel.onPropertySelect(it) }

        when (val report = state.report) {
            Resource.Uninitialized, Resource.Loading, Resource.Empty -> RentzyLoading(Modifier.fillMaxWidth().height(200.dp))
            is Resource.Error -> Text(report.throwable.message ?: "", color = tokens.danger)
            is Resource.Success -> ReportBody(
                report = report.data,
                strings = strings,
                currency = currency,
                exporting = state.exporting,
                exportError = state.exportError,
                onExport = { viewModel.exportPdf(strings, currency) },
            )
        }
    }
}

@Composable
private fun ReportBody(
    report: ReportSummary,
    strings: FinanceStrings,
    currency: String,
    exporting: Boolean,
    exportError: Boolean,
    onExport: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    // Income + Expense cards
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryCard(Modifier.weight(1f), strings.incomeLabel, formatCurrency(report.income, currency), Color(0xFFDCFCE7), Color(0xFF15803D))
        SummaryCard(Modifier.weight(1f), strings.expenseLabel, formatCurrency(report.expense, currency), Color(0xFFFEE2E2), Color(0xFFDC2626))
    }
    // Net card (brand gradient)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFF2E6E), Color(0xFFFF5A5C)))).padding(18.dp),
    ) {
        Column {
            Text(strings.netLabel, color = Color.White, style = MaterialTheme.typography.labelMedium)
            Text(formatCurrency(report.net, currency), color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
        }
    }
    // Category bars — hidden entirely when there are no expenses to break down
    if (report.categories.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated).padding(16.dp)) {
            Text(strings.perCategory, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(12.dp))
            report.categories.forEach { bar -> CategoryBar(bar, strings, currency) }
        }
    }
    // PDF export — the preview it opens offers share/save
    ExportRow(strings, exporting, exportError, onExport)
}

@Composable
private fun CategoryBar(bar: CategoryBreakdown, strings: FinanceStrings, currency: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.categoryLabel(bar), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(formatCurrency(bar.amount, currency), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFF1F2F5))) {
            Box(Modifier.fillMaxWidth(bar.pct.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(5.dp)).background(parseHex(bar.color)))
        }
    }
}

@Composable
private fun ExportRow(strings: FinanceStrings, exporting: Boolean, exportError: Boolean, onExport: () -> Unit) {
    Column {
        Box(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFEE2E2).copy(alpha = if (exporting) 0.6f else 1f))
                .clickable(enabled = !exporting, onClick = onExport),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (exporting) strings.generatingPdf else strings.exportPdf,
                color = Color(0xFFDC2626),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (exportError) {
            Spacer(Modifier.height(6.dp))
            Text(strings.exportFailed, color = RentzyTheme.tokens.danger, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SummaryCard(modifier: Modifier, label: String, value: String, bg: Color, fg: Color) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(bg).padding(14.dp)) {
        Column {
            Text(label, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Text(value, color = fg, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun StepperPill(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier.height(42.dp).clip(RoundedCornerShape(12.dp)).background(RentzyTheme.tokens.surfaceElevated)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(glyph, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun PropertyFilterRow(strings: FinanceStrings, state: ReportsState, onSelect: (Long?) -> Unit) {
    // Simple horizontal option: "All" + each property, selected one filled.
    val options = listOf<Pair<Long?, String>>(null to strings.allProperties) + state.propertyOptions.map { it.id to it.name }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (id, name) ->
            val selected = state.propertyId == id
            val bg = if (selected) MaterialTheme.colorScheme.primary else RentzyTheme.tokens.surfaceElevated
            val fg = if (selected) Color.White else RentzyTheme.tokens.mutedText
            Text(
                name, color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall,
                maxLines = 1, softWrap = false,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).clickable { onSelect(id) }.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

/** Parse a "#RRGGBB" string into a Compose Color (bars carry hex from ReportBuilder). */
private fun parseHex(hex: String): Color {
    val clean = hex.removePrefix("#")
    val r = clean.substring(0, 2).toInt(16)
    val g = clean.substring(2, 4).toInt(16)
    val b = clean.substring(4, 6).toInt(16)
    return Color(r, g, b)
}
