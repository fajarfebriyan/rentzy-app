package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantFormSheet(
    tenantId: Long,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit,
    // Distinguishes each time the caller opens this sheet (e.g. an incrementing nonce) so
    // koinViewModel resolves a FRESH TenantFormViewModel instead of reusing a cached one from
    // the host screen's ViewModelStore — a cached instance would carry a stale, already-non-null
    // savedTenantId and cause the LaunchedEffect below to auto-dismiss the sheet immediately.
    openKey: Int = 0,
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantFormViewModel = koinViewModel(key = "tenantForm-$tenantId-$openKey") { parametersOf(tenantId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state.savedTenantId) { state.savedTenantId?.let(onSaved) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (tenantId == 0L) strings.addTenantTitle else strings.editTenantTitle,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
            )
            RentzyLabeledField(strings.nameLabel, state.name, viewModel::onNameChange)
            RentzyLabeledField(strings.phoneField, state.phone, viewModel::onPhoneChange, keyboardType = KeyboardType.Phone)
            RentzyLabeledField(strings.emergencyField, state.emergencyContact, viewModel::onEmergencyChange, keyboardType = KeyboardType.Phone)
            RentzyLabeledField(strings.idField, state.idNumber, viewModel::onIdChange)
            RentzyLabeledField(strings.notesField, state.notes, viewModel::onNotesChange)
            RentzyButton(strings.saveTenant, onClick = viewModel::onSave, enabled = state.canSave)
        }
    }
}
