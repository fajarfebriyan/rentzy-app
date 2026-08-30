package com.rentzy.bills_impl.data

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.bills_api.model.LeaseOption
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

class BillRepository(
    private val billDao: BillDao,
    private val paymentDao: PaymentDao,
    private val leaseDao: LeaseDao,
    private val mapper: BillMapper,
    private val generator: BillScheduleGenerator,
) {
    // ---- List (11) ----

    /**
     * Bills list keyed off [today]: outstanding bills always shown, PAID bills only from
     * the last [PAID_HISTORY_MONTHS] months so the archive doesn't grow without bound.
     */
    fun observeBills(today: LocalDate): Flow<List<BillListItem>> {
        val paidSince = today.minus(DatePeriod(months = PAID_HISTORY_MONTHS)).toString()
        return billDao.observeBillListRows(paidSince).map { rows -> rows.map(mapper::toListItem) }
    }

    fun observeLeaseOptions(): Flow<List<LeaseOption>> =
        leaseDao.observeActiveLeaseOptions().map { rows ->
            rows.map { LeaseOption(leaseId = it.leaseId, tenant = it.tenantName, unit = it.unitLabel) }
        }

    // ---- Record payment (12) ----

    suspend fun getPaymentTarget(billId: Long): PaymentTarget? {
        val bill = billDao.getById(billId) ?: return null
        val paid = paymentDao.totalPaidForBill(billId)
        val row = billDao.observeBillListRows(ALL_HISTORY).first().firstOrNull { it.billId == billId }
        return PaymentTarget(
            billId = bill.id,
            leaseId = bill.leaseId,
            tenant = row?.tenantName.orEmpty(),
            unit = row?.unitLabel.orEmpty(),
            periodStart = bill.periodStart,
            amount = bill.amount,
            alreadyPaid = paid,
        )
    }

    suspend fun recordPayment(
        billId: Long,
        amount: Double,
        date: LocalDate,
        method: PaymentMethod,
        note: String?,
        today: LocalDate,
    ) {
        val bill = billDao.getById(billId) ?: return
        paymentDao.upsert(
            PaymentEntity(
                leaseId = bill.leaseId,
                billId = billId,
                date = date,
                amount = amount,
                method = method.name,
                note = note,
            ),
        )
        val totalPaid = paymentDao.totalPaidForBill(billId)
        billDao.upsert(bill.copy(status = statusFor(totalPaid, bill.amount, bill.dueDate, today)))
    }

    private fun statusFor(paid: Double, amount: Double, dueDate: LocalDate, today: LocalDate): BillStatus = when {
        paid >= amount -> BillStatus.PAID
        paid > 0.0 -> BillStatus.PARTIAL
        dueDate < today -> BillStatus.LATE
        else -> BillStatus.UNPAID
    }

    // ---- Manual bill (13) ----

    suspend fun createManualBill(
        leaseId: Long,
        description: String?,
        amount: Double,
        dueDate: LocalDate,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): Long = billDao.upsert(
        BillEntity(
            leaseId = leaseId,
            periodStart = periodStart,
            periodEnd = periodEnd,
            dueDate = dueDate,
            amount = amount,
            status = BillStatus.UNPAID,
            source = BillSource.MANUAL,
            description = description?.takeIf { it.isNotBlank() },
        ),
    )

    // ---- Delete / void ----

    /**
     * Removes a bill from every list and total. A MANUAL bill is hard-deleted (it is never
     * regenerated); an AUTO bill is voided instead — its row is kept so the auto-generator
     * still treats that billing period as billed and does not re-create it on the next refresh.
     */
    suspend fun deleteBill(billId: Long) {
        val bill = billDao.getById(billId) ?: return
        if (bill.source == BillSource.MANUAL) billDao.deleteById(billId) else billDao.voidById(billId)
    }

    // ---- Auto engine ----

    /** Serializes concurrent refreshes (root + screen-load) so the check-then-insert
     *  generation stays idempotent — a second caller sees the first's inserts. */
    private val refreshMutex = Mutex()

    suspend fun refreshBills(today: LocalDate) = refreshMutex.withLock {
        for (lease in leaseDao.activeLeases()) {
            val existing = billDao.forLease(lease.id).map { it.periodStart }.toSet()
            generator.billsToGenerate(lease, today, existing).forEach { billDao.upsert(it) }
        }
        billDao.overdueUnpaid(today.toString()).forEach { bill ->
            billDao.upsert(bill.copy(status = BillStatus.LATE))
        }
    }

    private companion object {
        /** How many months of PAID bills stay visible in the list. */
        const val PAID_HISTORY_MONTHS = 3

        /** Cutoff old enough to disable the paid-history window (fetch every bill). */
        const val ALL_HISTORY = "0001-01-01"
    }
}
