package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.tenants_impl.domain.ActiveLease
import com.rentzy.tenants_impl.domain.Tenant
import com.rentzy.tenants_impl.domain.TenantDetail
import com.rentzy.tenants_impl.domain.TenantListItem
import com.rentzy.tenants_impl.domain.TenantOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TenantRepository(
    private val tenantDao: TenantDao,
    private val leaseDao: LeaseDao,
    private val unitDao: UnitDao,
    private val mapper: TenantMapper,
) {
    fun observeTenantList(query: String, limit: Int): Flow<List<TenantListItem>> =
        tenantDao.observeTenantListRows(query, limit).map { rows -> rows.map(mapper::toListItem) }

    fun observeTenantOptions(): Flow<List<TenantOption>> =
        tenantDao.observeAll().map { list -> list.map { TenantOption(it.id, it.name) } }

    suspend fun getTenant(id: Long): Tenant? = tenantDao.getById(id)?.let(mapper::toDomain)

    suspend fun saveTenant(tenant: Tenant): Long = tenantDao.upsert(mapper.toEntity(tenant))

    suspend fun getTenantDetail(id: Long): TenantDetail? {
        val entity = tenantDao.getById(id) ?: return null
        val tenant = mapper.toDomain(entity)
        val row = tenantDao.getTenantDetailRow(id)
        val subtitle = TenantMapper.unitSubtitle(row?.unitLabel, row?.propertyName)
        val activeLeases = leaseDao.observeByTenant(id).first()
            .filter { it.status == LeaseStatus.ACTIVE }
            .sortedBy { it.startDate }
            .map { lease ->
                ActiveLease(
                    leaseId = lease.id,
                    unitLabel = unitDao.getById(lease.unitId)?.label.orEmpty(),
                    rentAmount = lease.rentAmount,
                    billingPeriod = lease.billingPeriod,
                    startDate = lease.startDate,
                )
            }
        return TenantDetail(tenant = tenant, unitSubtitle = subtitle, activeLeases = activeLeases)
    }
}
