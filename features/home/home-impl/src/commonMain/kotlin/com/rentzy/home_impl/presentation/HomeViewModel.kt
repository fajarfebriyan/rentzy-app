package com.rentzy.home_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getDashboardSummary: GetDashboardSummaryUseCase,
    private val getUpcomingBills: GetUpcomingBillsUseCase,
) : BaseViewModel<HomeState>(HomeState()) {

    init {
        refresh()
    }

    fun refresh() {
        // Only show the spinner on the first load; later refreshes (e.g. returning
        // to the tab after adding a property) update silently without flashing.
        if (currentState.summary !is Resource.Success) {
            setState { copy(summary = Resource.Loading, upcomingBills = Resource.Loading) }
        }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getDashboardSummary() }
                .onSuccess { s -> setState { copy(summary = Resource.Success(s)) } }
                .onFailure { e -> setState { copy(summary = Resource.Error(e)) } }
            runCatching { getUpcomingBills() }
                .onSuccess { bills ->
                    setState {
                        copy(upcomingBills = if (bills.isEmpty()) Resource.Empty else Resource.Success(bills))
                    }
                }
                .onFailure { e -> setState { copy(upcomingBills = Resource.Error(e)) } }
        }
    }
}
