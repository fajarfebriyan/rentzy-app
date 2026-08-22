package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.home_api.model.DashboardSummary

data class HomeState(
    val summary: Resource<DashboardSummary> = Resource.Uninitialized,
)
