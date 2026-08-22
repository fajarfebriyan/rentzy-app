package com.rentzy.home_impl.domain

import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_impl.data.HomeRepository

class GetDashboardSummaryUseCase(
    private val repository: HomeRepository,
) : NoParamUseCase<DashboardSummary>() {
    override suspend fun execute(): DashboardSummary = repository.getSummary()
}
