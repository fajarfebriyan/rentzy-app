package com.rentzy.property_impl.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyTextField
import com.rentzy.property_api.model.Property
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PropertyListScreen(
    modifier: Modifier = Modifier,
    onOpenProperty: (Long) -> Unit = {},
    viewModel: PropertyListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Add property") },
                icon = { Text("+") },
                onClick = viewModel::onAddClicked,
            )
        },
    ) { padding ->
        when (val properties = state.properties) {
            Resource.Uninitialized, Resource.Loading ->
                RentzyLoading(Modifier.fillMaxSize().padding(padding))
            Resource.Empty ->
                RentzyEmptyState(
                    title = "No properties yet",
                    message = "Tap “Add property” to create your first one.",
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            is Resource.Error ->
                RentzyEmptyState(
                    title = "Couldn't load properties",
                    message = properties.throwable.message,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            is Resource.Success ->
                PropertyList(
                    properties = properties.data,
                    onOpenProperty = onOpenProperty,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
        }
    }

    if (state.showAddDialog) {
        AddPropertyDialog(
            isSaving = state.isSaving,
            onDismiss = viewModel::onDismissDialog,
            onConfirm = viewModel::addProperty,
        )
    }
}

@Composable
private fun PropertyList(
    properties: List<Property>,
    onOpenProperty: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(properties, key = { it.id }) { property ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenProperty(property.id) },
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(property.name, style = MaterialTheme.typography.titleMedium)
                    if (property.address.isNotBlank()) {
                        Text(property.address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPropertyDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, address: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New property") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RentzyTextField(value = name, onValueChange = { name = it }, label = "Name")
                RentzyTextField(value = address, onValueChange = { address = it }, label = "Address")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, address) },
                enabled = !isSaving && name.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
