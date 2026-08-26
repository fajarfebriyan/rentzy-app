package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
import kotlinx.coroutines.launch

class TenantDetailViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getTenantDetail: GetTenantDetailUseCase,
    private val tenantId: Long,
) : BaseViewModel<TenantDetailState>(TenantDetailState()) {

    init { load() }

    fun load() {
        // Skip the spinner on a refresh so the existing detail stays visible while reloading.
        if (currentState.detail !is Resource.Success) setState { copy(detail = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getTenantDetail(tenantId) }
                .onSuccess { d -> setState { copy(detail = if (d == null) Resource.Empty else Resource.Success(d)) } }
                .onFailure { e -> setState { copy(detail = Resource.Error(e)) } }
        }
    }
}
