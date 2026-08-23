package com.rentzy.property_impl.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PropertyFormScreen(
    propertyId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: PropertyFormViewModel = koinViewModel { parametersOf(propertyId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = PropertyStrings(language)

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = if (state.isEditing) strings.editProperty else strings.newProperty,
        onBack = onBack,
        actionLabel = strings.save,
        onAction = viewModel::onSave,
        actionEnabled = state.canSave,
        modifier = modifier,
    ) {
        RentzyLabeledField(strings.fieldPropertyName, state.name, viewModel::onNameChange)
        RentzyLabeledField(strings.fieldAddress, state.address, viewModel::onAddressChange)
    }
}
