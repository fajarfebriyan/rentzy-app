package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import kotlinx.coroutines.launch

class BillsListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeBills: ObserveBillsUseCase,
    private val refreshBills: RefreshBillsUseCase,
) : BaseViewModel<BillsListState>(BillsListState()) {

    init {
        viewModelScope.launch(dispatchers.io) { runCatching { refreshBills() } }
        observe()
    }

    private fun observe() {
        setState { copy(items = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeBills().collect { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { error -> setState { copy(items = Resource.Error(error)) } }
        }
    }

    fun onFilterChange(filter: BillFilter) = setState { copy(filter = filter) }
}
