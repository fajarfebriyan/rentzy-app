package com.rentzy.finance_impl.presentation

import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.FinancePropertyOption

data class AddExpenseState(
    val amountText: String = "",
    val category: ExpenseCategory? = ExpenseCategory.MAINTENANCE,
    val customCategory: String = "",
    val usingCustom: Boolean = false,
    val propertyId: Long? = null,
    val propertyOptions: List<FinancePropertyOption> = emptyList(),
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    private val hasCategory: Boolean
        get() = if (usingCustom) customCategory.isNotBlank() else category != null
    val canSave: Boolean get() = amount > 0.0 && hasCategory && !isSaving
}
