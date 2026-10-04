package com.rentzy.home_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.BillListRow
import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.LeaseOptionRow
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.dao.UnitOptionRow
import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakePropertyDao(private val total: Int = 0) : PropertyDao {
    override suspend fun count(): Int = total
    override suspend fun upsert(property: PropertyEntity): Long = notUsed()
    override suspend fun delete(property: PropertyEntity) = notUsed()
    override fun observeAll(): Flow<List<PropertyEntity>> = notUsed()
    override suspend fun getById(id: Long): PropertyEntity? = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePaymentDao(
    private val incomeByRange: Map<Pair<String, String>, Double> = emptyMap(),
) : PaymentDao {
    override suspend fun totalIncomeBetween(start: String, end: String): Double =
        incomeByRange[start to end] ?: 0.0
    override suspend fun upsert(payment: PaymentEntity): Long = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun totalPaidForBill(billId: Long): Double = notUsed()
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = emptyList()
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> = emptyList()
    override suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeExpenseDao(private val expense: Double = 0.0) : ExpenseDao {
    override suspend fun totalExpenseBetween(start: String, end: String): Double = expense
    override fun observeBetween(start: String, end: String): Flow<List<ExpenseEntity>> = notUsed()
    override suspend fun categoryTotalsBetween(start: String, end: String): List<CategoryTotalRow> = notUsed()
    override suspend fun categoryTotalsBetweenForProperty(start: String, end: String, propertyId: Long): List<CategoryTotalRow> = notUsed()
    override suspend fun totalExpenseBetweenForProperty(start: String, end: String, propertyId: Long): Double = notUsed()
    override suspend fun upsert(expense: ExpenseEntity): Long = notUsed()
    override suspend fun delete(expense: ExpenseEntity) = notUsed()
    override fun observeAll(): Flow<List<ExpenseEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<ExpenseEntity>> = notUsed()
    override suspend fun getById(id: Long): ExpenseEntity? = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeUnitDao(private val total: Int = 0, private val occupied: Int = 0) : UnitDao {
    override suspend fun count(): Int = total
    override suspend fun countOccupied(): Int = occupied
    override suspend fun upsert(unit: UnitEntity): Long = notUsed()
    override suspend fun delete(unit: UnitEntity) = notUsed()
    override fun observeAll(): Flow<List<UnitEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>> = notUsed()
    override fun observeVacantOptions(): Flow<List<UnitOptionRow>> = notUsed()
    override suspend fun getById(id: Long): UnitEntity? = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeBillDao(
    private val outstanding: Double = 0.0,
    private val overdue: Int = 0,
    private val overdueAmount: Double = 0.0,
    private val upcoming: List<UpcomingBillRow> = emptyList(),
) : BillDao {
    override suspend fun totalOutstanding(): Double = outstanding
    override suspend fun countOverdue(today: String): Int = overdue
    override suspend fun overdueAmount(today: String): Double = overdueAmount
    override suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow> = upcoming
    override fun observeDueBefore(until: String): Flow<List<BillEntity>> = flowOf(emptyList())
    override suspend fun upsert(bill: BillEntity): Long = notUsed()
    override suspend fun delete(bill: BillEntity) = notUsed()
    override fun observeAll(): Flow<List<BillEntity>> = notUsed()
    override fun observeByStatus(status: String): Flow<List<BillEntity>> = notUsed()
    override fun observeByLease(leaseId: Long): Flow<List<BillEntity>> = notUsed()
    override fun observeBillListRows(paidSince: String): Flow<List<BillListRow>> = notUsed()
    override suspend fun forLease(leaseId: Long): List<BillEntity> = notUsed()
    override suspend fun overdueUnpaid(today: String): List<BillEntity> = notUsed()
    override suspend fun getById(id: Long): BillEntity? = notUsed()
    override suspend fun deleteById(id: Long) = notUsed()
    override suspend fun voidById(id: Long) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao : LeaseDao {
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = flowOf(emptyList())
    override suspend fun expiringWithTenantUnit(until: String, limit: Int): List<com.rentzy.database.dao.ExpiringLeaseRow> = notUsed()
    override suspend fun upsert(lease: LeaseEntity): Long = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override fun observeAll(): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun getById(id: Long): LeaseEntity? = notUsed()
    override suspend fun deleteAll() = notUsed()
    override suspend fun activeLeases(): List<LeaseEntity> = notUsed()
    override fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>> = notUsed()
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
