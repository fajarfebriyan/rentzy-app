package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.property_api.model.Property
import com.rentzy.property_api.model.UnitListItem

enum class UnitFilter { ALL, OCCUPIED, VACANT }

data class PropertyDetailState(
    val property: Property? = null,
    val units: Resource<List<UnitListItem>> = Resource.Uninitialized,
    val filter: UnitFilter = UnitFilter.ALL,
)
