package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_impl.data.FinanceDates
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import kotlinx.coroutines.launch

class ReportsViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val buildReport: BuildReportUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
    initialMonth: ReportRange = FinanceDates.currentMonth(),
) : BaseViewModel<ReportsState>(ReportsState(range = initialMonth)) {

    init {
        viewModelScope.launch(dispatchers.io) {
            runCatching { observePropertyOptions().collect { opts -> setState { copy(propertyOptions = opts) } } }
        }
        load()
    }

    private fun load() {
        setState { copy(report = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { buildReport(BuildReportUseCase.Params(currentState.range, currentState.propertyId)) }
                .onSuccess { summary -> setState { copy(report = Resource.Success(summary)) } }
                .onFailure { error -> setState { copy(report = Resource.Error(error)) } }
        }
    }

    fun onPrevMonth() { setState { copy(range = FinanceDates.prev(range)) }; load() }
    fun onNextMonth() { setState { copy(range = FinanceDates.next(range)) }; load() }
    fun onPropertySelect(propertyId: Long?) { setState { copy(propertyId = propertyId) }; load() }
}
