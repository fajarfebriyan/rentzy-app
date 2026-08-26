package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_impl.domain.DeleteExpenseUseCase
import com.rentzy.finance_impl.domain.GetExpenseUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_impl.domain.SaveExpenseUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class AddExpenseViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val saveExpense: SaveExpenseUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
    private val getExpense: GetExpenseUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    // 0 = adding a new expense; otherwise the id of the expense being edited.
    private val expenseId: Long = 0,
) : BaseViewModel<AddExpenseState>(AddExpenseState(expenseId = expenseId)) {

    init {
        viewModelScope.launch(dispatchers.io) {
            runCatching { observePropertyOptions().collect { opts -> setState { copy(propertyOptions = opts) } } }
        }
        if (expenseId != 0L) {
            viewModelScope.launch(dispatchers.io) {
                getExpense(expenseId)?.let { e ->
                    setState {
                        copy(
                            amountText = if (e.amount > 0) e.amount.toLong().toString() else "",
                            category = e.category,
                            customCategory = e.customCategory.orEmpty(),
                            usingCustom = e.category == null,
                            propertyId = e.propertyId,
                            date = e.date,
                        )
                    }
                }
            }
        }
    }

    fun onAmountChange(value: String) = setState { copy(amountText = value.filter { it.isDigit() }) }
    fun onCategorySelect(category: ExpenseCategory) = setState { copy(category = category, usingCustom = false) }
    fun onCustomCategoryChange(text: String) = setState { copy(customCategory = text, usingCustom = true) }
    fun onPropertySelect(propertyId: Long?) = setState { copy(propertyId = propertyId) }

    fun onSave() {
        if (!currentState.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val s = currentState
            runCatching {
                saveExpense(
                    SaveExpenseUseCase.Params(
                        id = s.expenseId,
                        amount = s.amount,
                        category = if (s.usingCustom) null else s.category,
                        customCategory = if (s.usingCustom) s.customCategory else null,
                        propertyId = s.propertyId,
                        // Keep the original date on edit; stamp today for a brand-new expense.
                        date = s.date ?: Clock.System.todayIn(TimeZone.currentSystemDefault()),
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }

    fun onDeleteClick() = setState { copy(showDeleteConfirm = true) }
    fun onDismissDelete() = setState { copy(showDeleteConfirm = false) }

    fun onConfirmDelete() {
        val id = currentState.expenseId
        if (id == 0L) return
        setState { copy(showDeleteConfirm = false) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { deleteExpense(id) }
            setState { copy(deleted = true) }
        }
    }
}
