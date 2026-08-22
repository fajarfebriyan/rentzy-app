package com.rentzy.home_impl.domain

import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.home_api.model.UpcomingBill
import com.rentzy.home_impl.data.HomeRepository

class GetUpcomingBillsUseCase(
    private val repository: HomeRepository,
) : NoParamUseCase<List<UpcomingBill>>() {
    override suspend fun execute(): List<UpcomingBill> = repository.getUpcomingBills()
}
