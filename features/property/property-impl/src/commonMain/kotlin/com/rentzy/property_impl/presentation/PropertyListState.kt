package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.property_api.model.Property

data class PropertyListState(
    val properties: Resource<List<Property>> = Resource.Uninitialized,
    val showAddDialog: Boolean = false,
    val isSaving: Boolean = false,
)
