package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.property_api.model.PropertyListItem

data class PropertyListState(
    val items: Resource<List<PropertyListItem>> = Resource.Uninitialized,
    val query: String = "",
)
