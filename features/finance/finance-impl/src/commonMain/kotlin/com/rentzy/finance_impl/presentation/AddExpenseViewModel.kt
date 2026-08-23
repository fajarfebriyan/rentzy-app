package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_impl.domain.AddExpenseUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class AddExpenseViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val addExpense: AddExpenseUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
) : BaseViewModel<AddExpenseState>(AddExpenseState()) {

    init {
        viewModelScope.launch(dispatchers.io) {
            runCatching { observePropertyOptions().collect { opts -> setState { copy(propertyOptions = opts) } } }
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
                addExpense(
                    AddExpenseUseCase.Params(
                        amount = s.amount,
                        category = if (s.usingCustom) null else s.category,
                        customCategory = if (s.usingCustom) s.customCategory else null,
                        propertyId = s.propertyId,
                        date = Clock.System.todayIn(TimeZone.currentSystemDefault()),
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
