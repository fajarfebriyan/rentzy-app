package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_impl.data.FinanceDates
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class ReportsViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val buildReport: BuildReportUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
    initialMonth: ReportRange = FinanceDates.currentMonth(),
) : BaseViewModel<ReportsState>(ReportsState(range = initialMonth)) {

    private var loadJob: Job? = null

    init {
        viewModelScope.launch(dispatchers.io) {
            runCatching { observePropertyOptions().collect { opts -> setState { copy(propertyOptions = opts) } } }
        }
        load()
    }

    /** Recompute the report — e.g. when the Report tab is reopened after an expense was added. */
    fun refresh() = load()

    private fun load() {
        loadJob?.cancel()
        // Only flash the spinner on the first load; a refresh keeps the current figures visible.
        if (currentState.report !is Resource.Success) setState { copy(report = Resource.Loading) }
        loadJob = viewModelScope.launch(dispatchers.io) {
            runCatching { buildReport(BuildReportUseCase.Params(currentState.range, currentState.propertyId)) }
                .onSuccess { summary -> setState { copy(report = Resource.Success(summary)) } }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    setState { copy(report = Resource.Error(error)) }
                }
        }
    }

    fun onPrevMonth() { setState { copy(range = FinanceDates.prev(range)) }; load() }
    fun onNextMonth() { setState { copy(range = FinanceDates.next(range)) }; load() }
    fun onPropertySelect(propertyId: Long?) { setState { copy(propertyId = propertyId) }; load() }
}
