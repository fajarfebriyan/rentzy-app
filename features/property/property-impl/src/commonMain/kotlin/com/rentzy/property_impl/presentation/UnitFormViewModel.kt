package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_api.model.RentalType
import com.rentzy.property_api.model.RentalUnit
import com.rentzy.property_impl.domain.EnsureDefaultRentalTypesUseCase
import com.rentzy.property_impl.domain.GetUnitUseCase
import com.rentzy.property_impl.domain.ObserveRentalTypesUseCase
import com.rentzy.property_impl.domain.SaveRentalTypeUseCase
import com.rentzy.property_impl.domain.SaveUnitUseCase
import kotlinx.coroutines.launch

class UnitFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getUnit: GetUnitUseCase,
    private val saveUnit: SaveUnitUseCase,
    private val observeRentalTypes: ObserveRentalTypesUseCase,
    private val saveRentalType: SaveRentalTypeUseCase,
    private val ensureDefaultRentalTypes: EnsureDefaultRentalTypesUseCase,
    private val args: Args,
) : BaseViewModel<UnitFormState>(UnitFormState(isEditing = args.unitId != 0L)) {

    data class Args(val propertyId: Long, val unitId: Long)

    init {
        viewModelScope.launch(dispatchers.io) {
            ensureDefaultRentalTypes(DEFAULT_TYPE_NAMES)
            if (args.unitId != 0L) {
                getUnit(args.unitId)?.let { unit ->
                    setState {
                        copy(
                            label = unit.label,
                            rentalTypeId = unit.rentalTypeId,
                            rentText = if (unit.baseRentAmount > 0) unit.baseRentAmount.toLong().toString() else "",
                            billingPeriod = unit.billingPeriod,
                            status = unit.status,
                        )
                    }
                }
            }
        }
        viewModelScope.launch(dispatchers.io) {
            observeRentalTypes().collect { types ->
                setState {
                    copy(
                        rentalTypes = types,
                        rentalTypeId = rentalTypeId ?: types.firstOrNull()?.id,
                    )
                }
            }
        }
    }

    fun onLabelChange(value: String) = setState { copy(label = value) }
    fun onRentChange(value: String) = setState { copy(rentText = value.filter { it.isDigit() }) }
    fun onRentalTypeSelected(id: Long) = setState { copy(rentalTypeId = id) }
    fun onBillingPeriodSelected(period: BillingPeriod) = setState { copy(billingPeriod = period) }

    fun onAddTypeClicked() = setState { copy(showAddTypeDialog = true, newTypeName = "") }
    fun onNewTypeNameChange(value: String) = setState { copy(newTypeName = value) }
    fun onDismissAddType() = setState { copy(showAddTypeDialog = false) }

    fun onConfirmAddType() {
        val name = currentState.newTypeName.trim()
        if (name.isBlank()) return
        setState { copy(showAddTypeDialog = false) }
        viewModelScope.launch(dispatchers.io) {
            val id = saveRentalType(RentalType(name = name))
            setState { copy(rentalTypeId = id) }
        }
    }

    fun onSave() {
        if (!currentState.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val s = currentState
            runCatching {
                saveUnit(
                    RentalUnit(
                        id = args.unitId,
                        propertyId = args.propertyId,
                        label = s.label.trim(),
                        rentalTypeId = s.rentalTypeId,
                        baseRentAmount = s.rentText.toDoubleOrNull() ?: 0.0,
                        billingPeriod = s.billingPeriod,
                        status = s.status,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }

    private companion object {
        val DEFAULT_TYPE_NAMES = listOf("Kamar Kos", "Rumah", "Ruko")
    }
}
