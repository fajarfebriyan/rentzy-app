package com.rentzy.bills_impl.data

import com.rentzy.bills_api.BillRefresher
import com.rentzy.bills_impl.domain.RefreshBillsUseCase

/** Adapts the Bills feature's [RefreshBillsUseCase] to the cross-feature [BillRefresher] contract. */
class BillRefresherImpl(private val refreshBills: RefreshBillsUseCase) : BillRefresher {
    override suspend fun refresh() {
        refreshBills()
    }
}
