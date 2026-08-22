package com.rentzy.home_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getDashboardSummary: GetDashboardSummaryUseCase,
) : BaseViewModel<HomeState>(HomeState()) {

    init {
        refresh()
    }

    fun refresh() {
        setState { copy(summary = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getDashboardSummary() }
                .onSuccess { summary -> setState { copy(summary = Resource.Success(summary)) } }
                .onFailure { error -> setState { copy(summary = Resource.Error(error)) } }
        }
    }
}
