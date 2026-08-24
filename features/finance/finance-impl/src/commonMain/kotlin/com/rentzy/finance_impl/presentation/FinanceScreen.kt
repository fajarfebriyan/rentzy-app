package com.rentzy.finance_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject

private enum class FinanceTab { EXPENSES, REPORT }

@Composable
fun FinanceScreen(
    modifier: Modifier = Modifier,
    settingsStore: SettingsStore = koinInject(),
) {
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = FinanceStrings(language)
    var tab by remember { mutableStateOf(FinanceTab.EXPENSES) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxWidth().background(RentzyTheme.tokens.surfaceElevated)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Text(
                strings.expensesTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TogglePill(strings.expensesTab, tab == FinanceTab.EXPENSES) { tab = FinanceTab.EXPENSES }
                TogglePill(strings.reportTab, tab == FinanceTab.REPORT) { tab = FinanceTab.REPORT }
            }
        }
        when (tab) {
            FinanceTab.EXPENSES -> ExpensesSubScreen(strings = strings)
            FinanceTab.REPORT -> ReportsSubScreen(strings = strings)
        }
    }
}

/** Neutral chip/track fill from the design (#F1F2F5) — there is no `surface` design token. */
private val NeutralFill = Color(0xFFF1F2F5)

@Composable
private fun TogglePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else NeutralFill
    val fg = if (selected) Color.White else RentzyTheme.tokens.mutedText
    Text(
        label,
        color = fg,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
