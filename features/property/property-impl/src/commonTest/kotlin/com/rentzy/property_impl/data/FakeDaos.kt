package com.rentzy.property_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.RentalTypeDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakePropertyDao(
    private val all: List<PropertyEntity> = emptyList(),
    private val byId: Map<Long, PropertyEntity> = all.associateBy { it.id },
) : PropertyDao {
    var upserted: PropertyEntity? = null
    var deleted: PropertyEntity? = null
    override fun observeAll(): Flow<List<PropertyEntity>> = flowOf(all)
    override suspend fun getById(id: Long): PropertyEntity? = byId[id]
    override suspend fun upsert(property: PropertyEntity): Long { upserted = property; return property.id.takeIf { it != 0L } ?: 99L }
    override suspend fun delete(property: PropertyEntity) { deleted = property }
    override suspend fun count(): Int = all.size
    override suspend fun deleteAll() = notUsed()
}

class FakeUnitDao(
    all: List<UnitEntity> = emptyList(),
) : UnitDao {
    // Mutable-backed so writes made via upsert() (e.g. by a test's fake LeaseEnder) are
    // visible to subsequent reads — needed to exercise a real end-lease "reload" round trip.
    private val units = all.associateBy { it.id }.toMutableMap()
    var upserted: UnitEntity? = null
    var deleted: UnitEntity? = null
    override fun observeAll(): Flow<List<UnitEntity>> = flowOf(units.values.toList())
    override fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>> = flowOf(units.values.filter { it.propertyId == propertyId })
    override suspend fun getById(id: Long): UnitEntity? = units[id]
    override suspend fun upsert(unit: UnitEntity): Long {
        upserted = unit
        val id = unit.id.takeIf { it != 0L } ?: 99L
        units[id] = unit.copy(id = id)
        return id
    }
    override suspend fun delete(unit: UnitEntity) { deleted = unit; units.remove(unit.id) }
    override suspend fun count(): Int = units.size
    override suspend fun countOccupied(): Int = notUsed()
    override fun observeVacantOptions(): Flow<List<com.rentzy.database.dao.UnitOptionRow>> = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeRentalTypeDao(
    private val all: List<RentalTypeEntity> = emptyList(),
    private val byId: Map<Long, RentalTypeEntity> = all.associateBy { it.id },
) : RentalTypeDao {
    val upserts = mutableListOf<RentalTypeEntity>()
    override fun observeAll(): Flow<List<RentalTypeEntity>> = flowOf(all)
    override suspend fun getById(id: Long): RentalTypeEntity? = byId[id]
    override suspend fun upsert(rentalType: RentalTypeEntity): Long { upserts += rentalType; return 1L }
    override suspend fun delete(rentalType: RentalTypeEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao(
    all: List<LeaseEntity> = emptyList(),
) : LeaseDao {
    // Mutable-backed — see FakeUnitDao comment.
    private val leases = all.associateBy { it.id }.toMutableMap()
    override fun observeAll(): Flow<List<LeaseEntity>> = flowOf(leases.values.toList())
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> = flowOf(leases.values.filter { it.unitId == unitId })
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun expiringWithTenantUnit(until: String, limit: Int): List<com.rentzy.database.dao.ExpiringLeaseRow> = notUsed()
    override suspend fun activeLeases(): List<LeaseEntity> = notUsed()
    override fun observeActiveLeaseOptions(): Flow<List<com.rentzy.database.dao.LeaseOptionRow>> = notUsed()
    override suspend fun getById(id: Long): LeaseEntity? = leases[id]
    override suspend fun upsert(lease: LeaseEntity): Long {
        val id = lease.id.takeIf { it != 0L } ?: 99L
        leases[id] = lease.copy(id = id)
        return id
    }
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeTenantDao(
    private val all: List<TenantEntity> = emptyList(),
    private val byId: Map<Long, TenantEntity> = all.associateBy { it.id },
) : TenantDao {
    override fun observeAll(): Flow<List<TenantEntity>> = flowOf(all)
    override suspend fun getById(id: Long): TenantEntity? = byId[id]
    override fun search(query: String): Flow<List<TenantEntity>> = notUsed()
    override fun observeTenantListRows(query: String, limit: Int): Flow<List<com.rentzy.database.dao.TenantListRow>> = notUsed()
    override suspend fun getTenantDetailRow(id: Long): com.rentzy.database.dao.TenantListRow? = notUsed()
    override suspend fun upsert(tenant: TenantEntity): Long = notUsed()
    override suspend fun delete(tenant: TenantEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeBillDao(
    private val byLease: Map<Long, List<BillEntity>> = emptyMap(),
) : BillDao {
    override fun observeByLease(leaseId: Long): Flow<List<BillEntity>> = flowOf(byLease[leaseId].orEmpty())
    override fun observeAll(): Flow<List<BillEntity>> = notUsed()
    override fun observeByStatus(status: String): Flow<List<BillEntity>> = notUsed()
    override fun observeDueBefore(until: String): Flow<List<BillEntity>> = notUsed()
    override suspend fun totalOutstanding(): Double = notUsed()
    override suspend fun countOverdue(today: String): Int = notUsed()
    override suspend fun overdueAmount(today: String): Double = notUsed()
    override suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<com.rentzy.database.dao.UpcomingBillRow> = notUsed()
    override fun observeBillListRows(paidSince: String): Flow<List<com.rentzy.database.dao.BillListRow>> = notUsed()
    override suspend fun forLease(leaseId: Long): List<BillEntity> = notUsed()
    override suspend fun overdueUnpaid(today: String): List<BillEntity> = notUsed()
    override suspend fun getById(id: Long): BillEntity? = notUsed()
    override suspend fun deleteById(id: Long) = notUsed()
    override suspend fun voidById(id: Long) = notUsed()
    override suspend fun upsert(bill: BillEntity): Long = notUsed()
    override suspend fun delete(bill: BillEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePaymentDao(
    private val byBill: Map<Long, List<PaymentEntity>> = emptyMap(),
) : PaymentDao {
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = flowOf(byBill[billId].orEmpty())
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun totalIncomeBetween(start: String, end: String): Double = notUsed()
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = emptyList()
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> = emptyList()
    override suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double = notUsed()
    override suspend fun totalPaidForBill(billId: Long): Double = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
    override suspend fun upsert(payment: PaymentEntity): Long = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
