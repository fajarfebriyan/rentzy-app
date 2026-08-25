package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.tenants_impl.domain.NewLeaseInput
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LeaseRepositoryTest {

    private fun vacantUnit(id: Long) = UnitEntity(
        id = id, propertyId = 1, label = "A2", rentalTypeId = null,
        baseRentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = UnitStatus.VACANT,
    )

    private fun repo(
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
        unitDao: FakeUnitDao = FakeUnitDao(),
        refresher: FakeBillRefresher = FakeBillRefresher(),
    ) = LeaseRepository(leaseDao, unitDao, refresher)

    @Test
    fun create_lease_inserts_active_lease_occupies_unit_and_refreshes() = runTest {
        val leaseDao = FakeLeaseDao()
        val unitDao = FakeUnitDao(initial = listOf(vacantUnit(4)))
        val refresher = FakeBillRefresher()
        val repo = repo(leaseDao, unitDao, refresher)

        repo.createLease(
            NewLeaseInput(
                unitId = 4, tenantId = 1, rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY,
                dueDayOfPeriod = 5, depositAmount = 850_000.0, startDate = LocalDate(2026, 9, 1), endDate = null,
            ),
        )

        val lease = leaseDao.leases.values.single()
        assertEquals(LeaseStatus.ACTIVE, lease.status)
        assertEquals(4, lease.unitId)
        assertEquals(UnitStatus.OCCUPIED, unitDao.units[4]!!.status)
        assertEquals(1, refresher.refreshCount)
    }

    @Test
    fun end_lease_marks_ended_and_frees_unit() = runTest {
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val leaseDao = FakeLeaseDao(initial = listOf(lease))
        val unitDao = FakeUnitDao(
            initial = listOf(vacantUnit(4).copy(status = UnitStatus.OCCUPIED)),
        )
        val repo = repo(leaseDao, unitDao)

        repo.endLease(7)

        assertEquals(LeaseStatus.ENDED, leaseDao.leases[7]!!.status)
        assertEquals(UnitStatus.VACANT, unitDao.units[4]!!.status)
    }

    @Test
    fun create_lease_on_already_occupied_unit_does_not_double_upsert_status() = runTest {
        val leaseDao = FakeLeaseDao()
        val unitDao = FakeUnitDao(initial = listOf(vacantUnit(4).copy(status = UnitStatus.OCCUPIED)))
        val repo = repo(leaseDao, unitDao)

        repo.createLease(
            NewLeaseInput(
                unitId = 4, tenantId = 1, rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY,
                dueDayOfPeriod = 5, depositAmount = 850_000.0, startDate = LocalDate(2026, 9, 1), endDate = null,
            ),
        )

        assertEquals(UnitStatus.OCCUPIED, unitDao.units[4]!!.status)
        assertEquals(0, unitDao.upserts.count { it.id == 4L })
    }

    @Test
    fun end_lease_on_already_vacant_unit_does_not_double_upsert_status() = runTest {
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val leaseDao = FakeLeaseDao(initial = listOf(lease))
        val unitDao = FakeUnitDao(initial = listOf(vacantUnit(4)))
        val repo = repo(leaseDao, unitDao)

        repo.endLease(7)

        assertEquals(UnitStatus.VACANT, unitDao.units[4]!!.status)
        assertEquals(0, unitDao.upserts.count { it.id == 4L })
    }
}
