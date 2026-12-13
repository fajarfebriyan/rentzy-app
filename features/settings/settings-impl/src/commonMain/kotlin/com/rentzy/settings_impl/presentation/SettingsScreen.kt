package com.rentzy.settings_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.ads.AdsConsent
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.platform.AppInfo
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Public privacy policy (also the Play Console URL); Play requires it to be reachable in-app. */
private const val PRIVACY_POLICY_URL = "https://rentzy.web.id/privacy/"

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenTenants: () -> Unit = {},
    onDataCleared: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
    appInfo: AppInfo = koinInject(),
    adsConsent: AdsConsent = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val adPrivacyRequired by adsConsent.privacyOptionsRequired.collectAsStateWithLifecycle()
    val s = SettingsStrings(state.language)
    var showLangPicker by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showOffsetPicker by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(state.dataCleared) {
        if (state.dataCleared) onDataCleared()
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        RentzyGradientHeader {
            Text(s.settingsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

            Section(s.prefsSection) {
                NavRow(s.languageRow, if (state.language == AppLanguage.ID) "Indonesia" else "English") { showLangPicker = true }
                Divider()
                InfoRow(s.currencyRow, s.currencyRupiah)
                // Required by Google UMP where privacy law applies (EEA/UK/CH): consent must stay changeable.
                if (adPrivacyRequired) {
                    Divider()
                    NavRow(s.adPrivacyRow, "") { adsConsent.showPrivacyOptions() }
                }
            }

            Section(s.dataSection) {
                NavRow(s.profileTitle, state.ownerName.ifBlank { s.profileNotSet }) { showProfileDialog = true }
                Divider()
                NavRow(s.allTenants, "") { onOpenTenants() }
                Divider()
                DangerRow(s.clearAllData, s.clearAllDataDetail) { showClearConfirm = true }
            }

            Section(s.remindersSection) {
                Text(s.remindersHint, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.mutedText, modifier = Modifier.padding(4.dp))
                ReminderToggleRow(
                    title = s.billDueReminder,
                    detail = s.billDueReminderDetail,
                    checked = state.billReminderEnabled,
                    onCheckedChange = viewModel::onToggleBillReminder,
                )
                if (state.billReminderEnabled) {
                    Divider()
                    NavRow(s.reminderOffsetRow, s.reminderOffsetValue(state.reminderOffsetDays)) { showOffsetPicker = true }
                }
                Divider()
                ReminderToggleRow(
                    title = s.leaseEndReminder,
                    detail = s.leaseEndDetail2,
                    checked = state.leaseReminderEnabled,
                    onCheckedChange = viewModel::onToggleLeaseReminder,
                )
                if (state.permissionDenied) {
                    Text(s.permissionDeniedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(4.dp))
                }
            }

            Section(s.aboutSection) {
                NavRow(s.privacyPolicyRow, "") { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } }
            }

            Text(s.footer(appInfo.versionName), style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
        }
    }

    if (showLangPicker) {
        PickerDialog(
            title = s.languageRow,
            options = listOf("English" to AppLanguage.EN, "Indonesia" to AppLanguage.ID),
            onDismiss = { showLangPicker = false },
            onPick = { viewModel.selectLanguage(it); showLangPicker = false },
        )
    }
    if (showProfileDialog) {
        ProfileDialog(
            strings = s,
            name = state.ownerName,
            phone = state.ownerPhone,
            onName = viewModel::onName,
            onPhone = viewModel::onPhone,
            onSave = { viewModel.saveProfile(); showProfileDialog = false },
            onDismiss = { showProfileDialog = false },
        )
    }
    if (showClearConfirm || state.clearingData) {
        ClearDataDialog(
            strings = s,
            busy = state.clearingData,
            onConfirm = { viewModel.clearAllData(); showClearConfirm = false },
            onDismiss = { showClearConfirm = false },
        )
    }
    if (state.clearDataFailed) {
        AlertDialog(
            onDismissRequest = viewModel::dismissClearDataError,
            confirmButton = { TextButton(onClick = viewModel::dismissClearDataError) { Text("OK") } },
            text = { Text(s.clearAllDataFailed) },
        )
    }
    if (showOffsetPicker) {
        PickerDialog(
            title = s.reminderOffsetRow,
            options = listOf(1, 2, 3, 5, 7).map { s.reminderOffsetValue(it) to it },
            onDismiss = { showOffsetPicker = false },
            onPick = { viewModel.selectReminderOffset(it); showOffsetPicker = false },
        )
    }
}

@Composable
private fun ClearDataDialog(strings: SettingsStrings, busy: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) {
                Text(strings.clearAllDataConfirm, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(strings.cancel) } },
        title = { Text(strings.clearAllDataConfirmTitle, fontWeight = FontWeight.Bold) },
        text = { Text(strings.clearAllDataConfirmBody) },
    )
}

/** A destructive settings row (red label), e.g. "delete all data". */
@Composable
private fun DangerRow(label: String, detail: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp, horizontal = 4.dp)) {
        Text(label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText)
    }
}

@Composable
private fun ProfileDialog(
    strings: SettingsStrings,
    name: String,
    phone: String,
    onName: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onSave) { Text(strings.saveProfile) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        title = { Text(strings.profileTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RentzyLabeledField(strings.ownerNameLabel, name, onName, placeholder = strings.ownerNamePlaceholder)
                RentzyLabeledField(strings.whatsappLabel, phone, onPhone, placeholder = "0812 3456 7890", keyboardType = KeyboardType.Phone)
            }
        },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.faintText)
        Column(
            Modifier.fillMaxWidth().clip(RentzyTheme.tokens.cardShape).background(RentzyTheme.tokens.surfaceElevated).padding(12.dp),
        ) { content() }
    }
}

@Composable
private fun NavRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("$value ›", color = RentzyTheme.tokens.mutedText, fontWeight = FontWeight.SemiBold)
    }
}

/** A non-tappable settings row that just displays a fixed value (e.g. the locked currency). */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(value, color = RentzyTheme.tokens.mutedText, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.mutedText)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RentzyTheme.tokens.hairline))
}

@Composable
private fun <T> PickerDialog(title: String, options: List<Pair<String, T>>, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("×") } },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (label, value) ->
                    Text(
                        label,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(value) }.padding(vertical = 14.dp),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
    )
}
