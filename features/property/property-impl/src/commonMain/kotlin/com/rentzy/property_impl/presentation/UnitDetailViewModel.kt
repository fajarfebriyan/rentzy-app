package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_api.model.LeaseEnder
import com.rentzy.property_impl.domain.GetUnitDetailUseCase
import kotlinx.coroutines.launch

class UnitDetailViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getUnitDetail: GetUnitDetailUseCase,
    private val leaseEnder: LeaseEnder,
    private val unitId: Long,
) : BaseViewModel<UnitDetailState>(UnitDetailState()) {

    init { load() }

    fun load() {
        // Skip the spinner on a refresh (e.g. returning after adding a lease/bill) so the
        // existing detail stays visible while the fresh data loads in.
        if (currentState.detail !is Resource.Success) setState { copy(detail = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getUnitDetail(unitId) }
                .onSuccess { d -> setState { copy(detail = if (d == null) Resource.Empty else Resource.Success(d)) } }
                .onFailure { e -> setState { copy(detail = Resource.Error(e)) } }
        }
    }

    fun endLease(leaseId: Long) {
        viewModelScope.launch(dispatchers.io) {
            runCatching { leaseEnder.endLease(leaseId) }
            load()
        }
    }
}
