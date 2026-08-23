package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.BillListItem

data class BillsListState(
    val items: Resource<List<BillListItem>> = Resource.Uninitialized,
    val filter: BillFilter = BillFilter.ALL,
) {
    /** The items visible under the active [filter]. */
    val visible: List<BillListItem>
        get() = (items as? Resource.Success)?.data?.let { list ->
            when (filter) {
                BillFilter.ALL -> list
                BillFilter.UNPAID -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.UNPAID }
                BillFilter.PARTIAL -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.PARTIAL }
                BillFilter.LATE -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.LATE }
            }
        } ?: emptyList()
}
