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
    // Grows in PAGE_SIZE steps as the user scrolls. Reset on every new search.
    private var limit = PAGE_SIZE

    init { subscribe("", showLoading = true) }

    private fun subscribe(query: String, showLoading: Boolean) {
        job?.cancel()
        if (showLoading) setState { copy(items = Resource.Loading) }
        job = viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeTenantList(ObserveTenantListUseCase.Params(query, limit)).collectLatest { list ->
                    setState {
                        copy(
                            items = if (list.isEmpty()) Resource.Empty else Resource.Success(list),
                            // A full window means the DB probably has more rows to reveal.
                            hasMore = list.size >= limit,
                            appending = false,
                        )
                    }
                }
            }.onFailure { e -> setState { copy(items = Resource.Error(e), appending = false) } }
        }
    }

    fun onQueryChange(query: String) {
        limit = PAGE_SIZE
        setState { copy(query = query) }
        subscribe(query, showLoading = true)
    }

    /** Widens the window by one page. Called when the user nears the end of the list. */
    fun loadMore() {
        val s = currentState
        if (!s.hasMore || s.appending || s.items !is Resource.Success) return
        limit += PAGE_SIZE
        setState { copy(appending = true) }
        subscribe(s.query, showLoading = false)
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
