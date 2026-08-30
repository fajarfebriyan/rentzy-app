package com.rentzy.tenants_impl.data

import com.rentzy.bills_api.BillRefresher
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.LeaseOptionRow
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.dao.UnitOptionRow
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTenantDao(
    initial: List<TenantEntity> = emptyList(),
    private val listRows: List<TenantListRow> = emptyList(),
) : TenantDao {
    val tenants = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<TenantEntity>()
    private val rowsFlow = MutableStateFlow(listRows)

    override suspend fun upsert(tenant: TenantEntity): Long {
        upserts += tenant
        val id = tenant.id.takeIf { it != 0L } ?: ((tenants.keys.maxOrNull() ?: 0L) + 1)
        tenants[id] = tenant.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): TenantEntity? = tenants[id]
    override fun observeTenantListRows(query: String, limit: Int): Flow<List<TenantListRow>> =
        rowsFlow.map { it.take(limit) }

    override suspend fun getTenantDetailRow(id: Long): TenantListRow? =
        listRows.firstOrNull { it.tenantId == id }
            ?: tenants[id]?.let { TenantListRow(it.id, it.name, it.phone, null, null, null) }

    override fun observeAll(): Flow<List<TenantEntity>> = MutableStateFlow(tenants.values.toList())
    override fun search(query: String): Flow<List<TenantEntity>> = notUsed()
    override suspend fun delete(tenant: TenantEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao(
    initial: List<LeaseEntity> = emptyList(),
) : LeaseDao {
    val leases = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<LeaseEntity>()
    private val byTenant = MutableStateFlow(initial)

    override suspend fun upsert(lease: LeaseEntity): Long {
        upserts += lease
        val id = lease.id.takeIf { it != 0L } ?: ((leases.keys.maxOrNull() ?: 0L) + 1)
        leases[id] = lease.copy(id = id)
        byTenant.value = leases.values.toList()
        return id
    }
    override suspend fun getById(id: Long): LeaseEntity? = leases[id]
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> =
        MutableStateFlow(leases.values.filter { it.tenantId == tenantId })

    override fun observeAll(): Flow<List<LeaseEntity>> = MutableStateFlow(leases.values.toList())
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> =
        MutableStateFlow(leases.values.filter { it.unitId == unitId })
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun expiringWithTenantUnit(until: String, limit: Int): List<com.rentzy.database.dao.ExpiringLeaseRow> = notUsed()
    override suspend fun activeLeases(): List<LeaseEntity> = leases.values.filter { it.status.name == "ACTIVE" }
    override fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>> = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeUnitDao(
    initial: List<UnitEntity> = emptyList(),
    private val vacantOptions: List<UnitOptionRow> = emptyList(),
) : UnitDao {
    val units = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<UnitEntity>()
    private val vacantFlow = MutableStateFlow(vacantOptions)

    override suspend fun upsert(unit: UnitEntity): Long {
        upserts += unit
        val id = unit.id.takeIf { it != 0L } ?: ((units.keys.maxOrNull() ?: 0L) + 1)
        units[id] = unit.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): UnitEntity? = units[id]
    override fun observeVacantOptions(): Flow<List<UnitOptionRow>> = vacantFlow

    override fun observeAll(): Flow<List<UnitEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>> = notUsed()
    override suspend fun count(): Int = notUsed()
    override suspend fun countOccupied(): Int = notUsed()
    override suspend fun delete(unit: UnitEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

/** Records whether a bill refresh was requested. */
class FakeBillRefresher : BillRefresher {
    var refreshCount = 0
        private set
    override suspend fun refresh() { refreshCount++ }
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
