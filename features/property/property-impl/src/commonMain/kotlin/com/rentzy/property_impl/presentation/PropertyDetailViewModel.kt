package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_impl.domain.GetPropertyUseCase
import com.rentzy.property_impl.domain.ObserveUnitListUseCase
import kotlinx.coroutines.launch

class PropertyDetailViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeUnitList: ObserveUnitListUseCase,
    private val getProperty: GetPropertyUseCase,
    private val propertyId: Long,
) : BaseViewModel<PropertyDetailState>(PropertyDetailState()) {

    init { load() }

    fun load() {
        viewModelScope.launch(dispatchers.io) {
            runCatching { getProperty(propertyId) }.onSuccess { p -> setState { copy(property = p) } }
        }
        setState { copy(units = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeUnitList(propertyId).collect { list ->
                    setState { copy(units = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { e -> setState { copy(units = Resource.Error(e)) } }
        }
    }

    fun onFilterChange(filter: UnitFilter) = setState { copy(filter = filter) }
}
