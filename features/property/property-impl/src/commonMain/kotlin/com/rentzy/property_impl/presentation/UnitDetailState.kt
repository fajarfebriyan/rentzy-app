package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.property_api.model.UnitDetail

data class UnitDetailState(
    val detail: Resource<UnitDetail> = Resource.Uninitialized,
)
