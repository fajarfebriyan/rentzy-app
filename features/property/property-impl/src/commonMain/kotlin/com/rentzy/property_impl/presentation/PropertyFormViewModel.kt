package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_api.model.Property
import com.rentzy.property_impl.domain.GetPropertyUseCase
import com.rentzy.property_impl.domain.SavePropertyUseCase
import kotlinx.coroutines.launch

class PropertyFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getProperty: GetPropertyUseCase,
    private val saveProperty: SavePropertyUseCase,
    private val propertyId: Long,
) : BaseViewModel<PropertyFormState>(PropertyFormState(isEditing = propertyId != 0L)) {

    init {
        if (propertyId != 0L) {
            viewModelScope.launch(dispatchers.io) {
                getProperty(propertyId)?.let { p ->
                    setState { copy(name = p.name, address = p.address) }
                }
            }
        }
    }

    fun onNameChange(value: String) = setState { copy(name = value) }
    fun onAddressChange(value: String) = setState { copy(address = value) }

    fun onSave() {
        if (!currentState.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                saveProperty(Property(id = propertyId, name = currentState.name.trim(), address = currentState.address.trim()))
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
