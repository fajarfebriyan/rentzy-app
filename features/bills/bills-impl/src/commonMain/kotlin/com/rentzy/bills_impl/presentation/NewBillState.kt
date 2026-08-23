package com.rentzy.bills_impl.presentation

import com.rentzy.bills_api.model.LeaseOption
import kotlinx.datetime.LocalDate

data class NewBillState(
    val leaseOptions: List<LeaseOption> = emptyList(),
    val leaseId: Long? = null,
    val description: String = "",
    val amountText: String = "",
    val dueDate: LocalDate? = null,
    val period: LocalDate? = null,   // first-of-month anchor for the billing period
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    val canSave: Boolean
        get() = leaseId != null && amount > 0.0 && dueDate != null && period != null && !isSaving
}
