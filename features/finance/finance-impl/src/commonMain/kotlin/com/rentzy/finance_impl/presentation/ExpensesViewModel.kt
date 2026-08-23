package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_impl.data.FinanceDates
import com.rentzy.finance_impl.domain.ObserveMonthExpensesUseCase
import kotlinx.coroutines.launch

class ExpensesViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeMonthExpenses: ObserveMonthExpensesUseCase,
) : BaseViewModel<ExpensesState>(ExpensesState(month = FinanceDates.currentMonth())) {

    init { observe() }

    private fun observe() {
        setState { copy(items = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeMonthExpenses(currentState.month).collect { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { error -> setState { copy(items = Resource.Error(error)) } }
        }
    }
}
