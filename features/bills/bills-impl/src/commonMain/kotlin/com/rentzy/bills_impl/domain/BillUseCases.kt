package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.bills_api.model.LeaseOption
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget
import com.rentzy.bills_impl.data.BillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Streams all bills joined to tenant/unit for the list (11). */
class ObserveBillsUseCase(private val repository: BillRepository) :
    NoParamUseCase<Flow<List<BillListItem>>>() {
    override suspend fun execute(): Flow<List<BillListItem>> =
        repository.observeBills(Clock.System.todayIn(TimeZone.currentSystemDefault()))
}

/** Streams active leases for the manual-bill dropdown (13). */
class ObserveLeaseOptionsUseCase(private val repository: BillRepository) :
    NoParamUseCase<Flow<List<LeaseOption>>>() {
    override suspend fun execute(): Flow<List<LeaseOption>> = repository.observeLeaseOptions()
}

/** Loads amount/already-paid for the record-payment sheet (12). */
class GetPaymentTargetUseCase(private val repository: BillRepository) :
    BaseUseCase<Long, PaymentTarget?>() {
    override suspend fun execute(params: Long): PaymentTarget? = repository.getPaymentTarget(params)
}

/** Records a full/partial payment and recomputes the bill status. */
class RecordPaymentUseCase(private val repository: BillRepository) :
    BaseUseCase<RecordPaymentUseCase.Params, Unit>() {
    data class Params(
        val billId: Long,
        val amount: Double,
        val date: LocalDate,
        val method: PaymentMethod,
        val note: String?,
    )
    override suspend fun execute(params: Params) = repository.recordPayment(
        billId = params.billId, amount = params.amount, date = params.date,
        method = params.method, note = params.note,
        today = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    )
}

/** Creates a manual one-off bill (13). */
class CreateManualBillUseCase(private val repository: BillRepository) :
    BaseUseCase<CreateManualBillUseCase.Params, Long>() {
    data class Params(
        val leaseId: Long,
        val description: String?,
        val amount: Double,
        val dueDate: LocalDate,
        val periodStart: LocalDate,
        val periodEnd: LocalDate,
    )
    override suspend fun execute(params: Params): Long = repository.createManualBill(
        leaseId = params.leaseId, description = params.description, amount = params.amount,
        dueDate = params.dueDate, periodStart = params.periodStart, periodEnd = params.periodEnd,
    )
}

/** Deletes a manual bill, or voids an auto bill so it disappears without being regenerated. */
class DeleteBillUseCase(private val repository: BillRepository) : BaseUseCase<Long, Unit>() {
    override suspend fun execute(params: Long) = repository.deleteBill(params)
}

/** Idempotently generates missing recurring bills + marks overdue bills LATE. */
class RefreshBillsUseCase(private val repository: BillRepository) : NoParamUseCase<Unit>() {
    override suspend fun execute() =
        repository.refreshBills(Clock.System.todayIn(TimeZone.currentSystemDefault()))
}
