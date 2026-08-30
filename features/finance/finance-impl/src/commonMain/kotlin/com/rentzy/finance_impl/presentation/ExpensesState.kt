package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.ReportRange

data class ExpensesState(
    val month: ReportRange,
    val atCurrentMonth: Boolean = true, // disables forward navigation on the current month
    val items: Resource<List<ExpenseListItem>> = Resource.Uninitialized,
) {
    val monthTotal: Double
        get() = (items as? Resource.Success)?.data?.sumOf { it.amount } ?: 0.0
}
