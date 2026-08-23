package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_impl.domain.ObservePropertyListUseCase
import kotlinx.coroutines.launch

class PropertyListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observePropertyList: ObservePropertyListUseCase,
) : BaseViewModel<PropertyListState>(PropertyListState()) {

    init { observe() }

    private fun observe() {
        setState { copy(items = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observePropertyList().collect { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { error -> setState { copy(items = Resource.Error(error)) } }
        }
    }

    fun onQueryChange(query: String) = setState { copy(query = query) }
}
