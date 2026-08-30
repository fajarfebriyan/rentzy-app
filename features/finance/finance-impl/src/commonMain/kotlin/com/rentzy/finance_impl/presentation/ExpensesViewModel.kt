package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_impl.data.FinanceDates
import com.rentzy.finance_impl.domain.ObserveMonthExpensesUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ExpensesViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeMonthExpenses: ObserveMonthExpensesUseCase,
) : BaseViewModel<ExpensesState>(
    ExpensesState(month = FinanceDates.currentMonth(), atCurrentMonth = true),
) {

    private var observeJob: Job? = null

    init { observe() }

    /** Step to the previous calendar month. */
    fun showPreviousMonth() = changeMonth(FinanceDates.prev(currentState.month))

    /** Step to the next month, never past the current calendar month. */
    fun showNextMonth() {
        val next = FinanceDates.next(currentState.month)
        if (!isFuture(next)) changeMonth(next)
    }

    private fun changeMonth(month: ReportRange) {
        if (month == currentState.month) return
        setState { copy(month = month, atCurrentMonth = month == FinanceDates.currentMonth()) }
        observe()
    }

    /** A month strictly after the current calendar month (guards forward navigation). */
    private fun isFuture(month: ReportRange): Boolean {
        val current = FinanceDates.currentMonth()
        return month.year * 12 + month.month > current.year * 12 + current.month
    }

    private fun observe() {
        observeJob?.cancel()
        setState { copy(items = Resource.Loading) }
        observeJob = viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeMonthExpenses(currentState.month).collect { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { error -> setState { copy(items = Resource.Error(error)) } }
        }
    }
}
