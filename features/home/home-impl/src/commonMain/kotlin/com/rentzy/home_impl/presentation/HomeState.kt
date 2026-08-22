package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill

data class HomeState(
    val summary: Resource<DashboardSummary> = Resource.Uninitialized,
    val upcomingBills: Resource<List<UpcomingBill>> = Resource.Uninitialized,
)
