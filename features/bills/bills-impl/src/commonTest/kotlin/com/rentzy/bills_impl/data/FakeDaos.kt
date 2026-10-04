package com.rentzy.bills_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.BillListRow
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.LeaseOptionRow
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.baseclass.domain.BillStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

/** Records upserts and lets tests read them back. Backing bills are mutable so status recompute is observable. */
class FakeBillDao(
    initial: List<BillEntity> = emptyList(),
    private val listRows: List<BillListRow> = emptyList(),
) : BillDao {
    val bills = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<BillEntity>()
    private val rowsFlow = MutableStateFlow(listRows)

    override suspend fun upsert(bill: BillEntity): Long {
        upserts += bill
        val id = bill.id.takeIf { it != 0L } ?: ((bills.keys.maxOrNull() ?: 0L) + 1)
        bills[id] = bill.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): BillEntity? = bills[id]
    override suspend fun deleteById(id: Long) { bills.remove(id) }
    override suspend fun voidById(id: Long) { bills[id]?.let { bills[id] = it.copy(voided = true) } }
    override suspend fun forLease(leaseId: Long): List<BillEntity> = bills.values.filter { it.leaseId == leaseId }
    override suspend fun overdueUnpaid(today: String): List<BillEntity> {
        val cutoff = LocalDate.parse(today)
        return bills.values.filter {
            it.status in setOf(BillStatus.UNPAID, BillStatus.PARTIAL) && it.dueDate < cutoff
        }
    }
    override fun observeBillListRows(paidSince: String): Flow<List<BillListRow>> = rowsFlow

    override fun observeAll(): Flow<List<BillEntity>> = notUsed()
    override fun observeByStatus(status: String): Flow<List<BillEntity>> = notUsed()
    override fun observeByLease(leaseId: Long): Flow<List<BillEntity>> = notUsed()
    override fun observeDueBefore(until: String): Flow<List<BillEntity>> = notUsed()
    override suspend fun totalOutstanding(): Double = notUsed()
    override suspend fun countOverdue(today: String): Int = notUsed()
    override suspend fun overdueAmount(today: String): Double = notUsed()
    override suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow> = notUsed()
    override suspend fun delete(bill: BillEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePaymentDao(
    private val paidByBill: MutableMap<Long, Double> = mutableMapOf(),
) : PaymentDao {
    val upserts = mutableListOf<PaymentEntity>()
    override suspend fun upsert(payment: PaymentEntity): Long {
        upserts += payment
        payment.billId?.let { paidByBill[it] = (paidByBill[it] ?: 0.0) + payment.amount }
        return 1L
    }
    override suspend fun totalPaidForBill(billId: Long): Double = paidByBill[billId] ?: 0.0
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = notUsed()
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun totalIncomeBetween(start: String, end: String): Double = notUsed()
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = emptyList()
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> = emptyList()
    override suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao(
    private val active: List<LeaseEntity> = emptyList(),
    private val options: List<LeaseOptionRow> = emptyList(),
) : LeaseDao {
    private val optionsFlow = kotlinx.coroutines.flow.MutableStateFlow(options)
    override suspend fun activeLeases(): List<LeaseEntity> = active
    override fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>> = optionsFlow
    override suspend fun getById(id: Long): LeaseEntity? = active.firstOrNull { it.id == id }
    override fun observeAll(): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun expiringWithTenantUnit(until: String, limit: Int): List<com.rentzy.database.dao.ExpiringLeaseRow> = notUsed()
    override suspend fun upsert(lease: LeaseEntity): Long = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
