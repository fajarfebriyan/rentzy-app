package com.rentzy.bills_impl.presentation

import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget

data class RecordPaymentState(
    val target: PaymentTarget? = null,
    val amountText: String = "",
    val method: PaymentMethod = PaymentMethod.TRANSFER,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    val remainingAfter: Double
        get() = ((target?.remaining ?: 0.0) - amount).coerceAtLeast(0.0)
    val canSave: Boolean get() = target != null && amount > 0.0 && !isSaving
}
