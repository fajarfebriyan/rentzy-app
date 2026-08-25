package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TenantsListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeTenantList: ObserveTenantListUseCase,
) : BaseViewModel<TenantsListState>(TenantsListState()) {

    private var job: Job? = null

    init { subscribe("") }

    private fun subscribe(query: String) {
        job?.cancel()
        setState { copy(items = Resource.Loading) }
        job = viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeTenantList(query).collectLatest { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { e -> setState { copy(items = Resource.Error(e)) } }
        }
    }

    fun onQueryChange(query: String) {
        setState { copy(query = query) }
        subscribe(query)
    }
}
