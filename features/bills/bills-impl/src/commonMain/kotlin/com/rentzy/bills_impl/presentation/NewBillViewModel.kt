package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class NewBillViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeLeaseOptions: ObserveLeaseOptionsUseCase,
    private val createManualBill: CreateManualBillUseCase,
    private val preselectedLeaseId: Long,
) : BaseViewModel<NewBillState>(NewBillState()) {

    init {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        setState { copy(dueDate = today, period = LocalDate(today.year, today.monthNumber, 1)) }
        if (preselectedLeaseId != 0L) setState { copy(leaseId = preselectedLeaseId) }
        viewModelScope.launch(dispatchers.io) {
            observeLeaseOptions().collect { options ->
                setState { copy(leaseOptions = options, leaseId = leaseId ?: options.firstOrNull()?.leaseId) }
            }
        }
    }

    fun onLeaseSelected(id: Long) = setState { copy(leaseId = id) }
    fun onDescriptionChange(value: String) = setState { copy(description = value) }
    fun onAmountChange(value: String) = setState { copy(amountText = value.filter { it.isDigit() }) }
    fun onDueDateChange(date: LocalDate) = setState { copy(dueDate = date) }
    fun onPeriodChange(monthAnchor: LocalDate) =
        setState { copy(period = LocalDate(monthAnchor.year, monthAnchor.monthNumber, 1)) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        val periodStart = s.period!!
        val periodEnd = periodStart.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                createManualBill(
                    CreateManualBillUseCase.Params(
                        leaseId = s.leaseId!!,
                        description = s.description,
                        amount = s.amount,
                        dueDate = s.dueDate!!,
                        periodStart = periodStart,
                        periodEnd = periodEnd,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
