package com.rentzy.finance_impl.presentation

import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.FinancePropertyOption
import kotlinx.datetime.LocalDate

data class AddExpenseState(
    val expenseId: Long = 0,
    val amountText: String = "",
    val category: ExpenseCategory? = ExpenseCategory.MAINTENANCE,
    val customCategory: String = "",
    val usingCustom: Boolean = false,
    val propertyId: Long? = null,
    val propertyOptions: List<FinancePropertyOption> = emptyList(),
    // Original entry date when editing, so a save doesn't reset it to today. Null = new expense.
    val date: LocalDate? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val deleted: Boolean = false,
) {
    val isEditing: Boolean get() = expenseId != 0L
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    private val hasCategory: Boolean
        get() = if (usingCustom) customCategory.isNotBlank() else category != null
    val canSave: Boolean get() = amount > 0.0 && hasCategory && !isSaving
}
