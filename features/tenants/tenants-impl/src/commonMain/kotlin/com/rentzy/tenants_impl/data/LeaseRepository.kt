package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.bills_api.BillRefresher
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.tenants_impl.domain.NewLeaseInput
import com.rentzy.tenants_impl.domain.UnitOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LeaseRepository(
    private val leaseDao: LeaseDao,
    private val unitDao: UnitDao,
    private val billRefresher: BillRefresher,
) {
    fun observeVacantUnits(): Flow<List<UnitOption>> =
        unitDao.observeVacantOptions().map { rows ->
            rows.map { UnitOption(it.unitId, "${it.label} · ${it.propertyName}", it.baseRentAmount, it.billingPeriod) }
        }

    suspend fun createLease(input: NewLeaseInput): Long {
        val id = leaseDao.upsert(
            LeaseEntity(
                unitId = input.unitId,
                tenantId = input.tenantId,
                startDate = input.startDate,
                endDate = input.endDate,
                rentAmount = input.rentAmount,
                billingPeriod = input.billingPeriod,
                dueDayOfPeriod = input.dueDayOfPeriod,
                depositAmount = input.depositAmount,
                status = LeaseStatus.ACTIVE,
            ),
        )
        unitDao.getById(input.unitId)?.let { unit ->
            if (unit.status != UnitStatus.OCCUPIED) unitDao.upsert(unit.copy(status = UnitStatus.OCCUPIED))
        }
        billRefresher.refresh()
        return id
    }

    suspend fun endLease(leaseId: Long) {
        val lease = leaseDao.getById(leaseId) ?: return
        leaseDao.upsert(lease.copy(status = LeaseStatus.ENDED))
        unitDao.getById(lease.unitId)?.let { unit ->
            if (unit.status != UnitStatus.VACANT) unitDao.upsert(unit.copy(status = UnitStatus.VACANT))
        }
    }
}
