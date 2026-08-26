package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.NewLeaseInput
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class LeaseFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeVacantUnits: ObserveVacantUnitsUseCase,
    private val observeTenantOptions: ObserveTenantOptionsUseCase,
    private val createLease: CreateLeaseUseCase,
    private val preselectedUnitId: Long,
) : BaseViewModel<LeaseFormState>(LeaseFormState()) {

    init {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        setState { copy(startDate = today, dueDayText = today.dayOfMonth.toString()) }

        viewModelScope.launch(dispatchers.io) {
            observeVacantUnits().collect { units ->
                setState {
                    val chosen = unitId ?: preselectedUnitId.takeIf { it != 0L }
                    val prefill = units.firstOrNull { it.unitId == chosen }
                    copy(
                        unitOptions = units,
                        unitId = chosen,
                        rentText = if (rentText.isBlank() && prefill != null) prefill.baseRentAmount.toLong().toString() else rentText,
                        period = prefill?.billingPeriod ?: period,
                    )
                }
            }
        }
        viewModelScope.launch(dispatchers.io) {
            observeTenantOptions().collect { options -> setState { copy(tenantOptions = options) } }
        }
    }

    fun onUnitSelected(id: Long) = setState {
        val prefill = unitOptions.firstOrNull { it.unitId == id }
        copy(
            unitId = id,
            rentText = prefill?.baseRentAmount?.toLong()?.toString() ?: rentText,
            period = prefill?.billingPeriod ?: period,
        )
    }
    fun onTenantSelected(id: Long) = setState { copy(tenantId = id) }
    fun onRentChange(v: String) = setState { copy(rentText = v.filter { it.isDigit() }) }
    fun onPeriodChange(p: BillingPeriod) = setState { copy(period = p) }
    // Keep only digits (max 2) so pasted/typed input stays a valid day; allow empty while editing.
    fun onDueDayChange(v: String) = setState { copy(dueDayText = v.filter { it.isDigit() }.take(2)) }
    fun onDepositChange(v: String) = setState { copy(depositText = v.filter { it.isDigit() }) }
    fun onStartChange(d: LocalDate) = setState { copy(startDate = d) }
    fun onEndChange(d: LocalDate?) = setState { copy(endDate = d) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                createLease(
                    NewLeaseInput(
                        unitId = s.unitId!!,
                        tenantId = s.tenantId!!,
                        rentAmount = s.rentAmount,
                        billingPeriod = s.period,
                        dueDayOfPeriod = s.dueDay,
                        depositAmount = s.depositAmount,
                        startDate = s.startDate!!,
                        endDate = s.endDate,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
