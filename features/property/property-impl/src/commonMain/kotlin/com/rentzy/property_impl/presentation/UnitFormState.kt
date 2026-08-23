package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.property_api.model.RentalType

data class UnitFormState(
    val isEditing: Boolean = false,
    val label: String = "",
    val rentalTypeId: Long? = null,
    val rentText: String = "",
    val billingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
    val status: UnitStatus = UnitStatus.VACANT,
    val rentalTypes: List<RentalType> = emptyList(),
    val showAddTypeDialog: Boolean = false,
    val newTypeName: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = label.isNotBlank() && !isSaving
    val selectedTypeName: String get() = rentalTypes.firstOrNull { it.id == rentalTypeId }?.name.orEmpty()
}
