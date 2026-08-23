package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class RecordPaymentViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getPaymentTarget: GetPaymentTargetUseCase,
    private val recordPayment: RecordPaymentUseCase,
    private val billId: Long,
) : BaseViewModel<RecordPaymentState>(RecordPaymentState()) {

    init {
        viewModelScope.launch(dispatchers.io) {
            getPaymentTarget(billId)?.let { target ->
                setState { copy(target = target, amountText = target.remaining.toLong().toString()) }
            }
        }
    }

    fun onAmountChange(value: String) = setState { copy(amountText = value.filter { it.isDigit() }) }
    fun onMethodChange(method: PaymentMethod) = setState { copy(method = method) }

    fun onSave() {
        if (!currentState.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val s = currentState
            runCatching {
                recordPayment(
                    RecordPaymentUseCase.Params(
                        billId = billId,
                        amount = s.amount,
                        date = Clock.System.todayIn(TimeZone.currentSystemDefault()),
                        method = s.method,
                        note = null,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
