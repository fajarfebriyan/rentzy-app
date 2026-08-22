package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_api.model.Property
import com.rentzy.property_impl.domain.DeletePropertyUseCase
import com.rentzy.property_impl.domain.ObservePropertiesUseCase
import com.rentzy.property_impl.domain.SavePropertyUseCase
import kotlinx.coroutines.launch

class PropertyListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeProperties: ObservePropertiesUseCase,
    private val saveProperty: SavePropertyUseCase,
    private val deleteProperty: DeletePropertyUseCase,
) : BaseViewModel<PropertyListState>(PropertyListState()) {

    init {
        observe()
    }

    private fun observe() {
        setState { copy(properties = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeProperties().collect { list ->
                    setState {
                        copy(properties = if (list.isEmpty()) Resource.Empty else Resource.Success(list))
                    }
                }
            }.onFailure { error ->
                setState { copy(properties = Resource.Error(error)) }
            }
        }
    }

    fun onAddClicked() = setState { copy(showAddDialog = true) }

    fun onDismissDialog() = setState { copy(showAddDialog = false) }

    fun addProperty(name: String, address: String) {
        if (name.isBlank()) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { saveProperty(Property(name = name.trim(), address = address.trim())) }
            setState { copy(isSaving = false, showAddDialog = false) }
        }
    }

    fun delete(property: Property) {
        viewModelScope.launch(dispatchers.io) { deleteProperty(property) }
    }
}
