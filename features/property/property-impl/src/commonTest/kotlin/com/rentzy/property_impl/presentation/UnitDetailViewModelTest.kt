package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.property_impl.data.FakeBillDao
import com.rentzy.property_impl.data.FakeLeaseDao
import com.rentzy.property_impl.data.FakePaymentDao
import com.rentzy.property_impl.data.FakePropertyDao
import com.rentzy.property_impl.data.FakeRentalTypeDao
import com.rentzy.property_impl.data.FakeTenantDao
import com.rentzy.property_impl.data.FakeUnitDao
import com.rentzy.property_impl.data.PropertyMapper
import com.rentzy.property_impl.data.PropertyRepository
import com.rentzy.property_impl.domain.GetUnitDetailUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnitDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }
    private val d = LocalDate(2026, 8, 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun loads_unit_detail_into_success() = runTest(testDispatcher) {
        val unitDao = FakeUnitDao(listOf(UnitEntity(id = 1, propertyId = 7, label = "A3", baseRentAmount = 850_000.0, status = UnitStatus.OCCUPIED)))
        val leaseDao = FakeLeaseDao(listOf(LeaseEntity(id = 10, unitId = 1, tenantId = 100, startDate = d, rentAmount = 850_000.0, dueDayOfPeriod = 22, status = LeaseStatus.ACTIVE)))
        val repo = PropertyRepository(
            FakePropertyDao(listOf(PropertyEntity(id = 7, name = "Kos Melati"))),
            unitDao,
            FakeRentalTypeDao(),
            leaseDao,
            FakeTenantDao(listOf(TenantEntity(id = 100, name = "Siti Rahayu", phone = "+62 812"))),
            FakeBillDao(mapOf(10L to listOf(BillEntity(id = 1, leaseId = 10, periodStart = d, periodEnd = d, dueDate = d, amount = 850_000.0, status = BillStatus.UNPAID)))),
            FakePaymentDao(), PropertyMapper(),
        )
        val vm = UnitDetailViewModel(dispatchers, GetUnitDetailUseCase(repo), FakeLeaseEnder(leaseDao, unitDao), unitId = 1)
        advanceUntilIdle()
        val detail = vm.state.value.detail
        assertTrue(detail is Resource.Success)
        assertEquals("Siti Rahayu", detail.data.tenant?.name)
        assertEquals(1, detail.data.bills.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun endLease_calls_leaseEnder_and_reloads() = runTest(testDispatcher) {
        // Same fake DAO instances feed both the repository (reads) and the lease-ender
        // (writes), so this exercises the full end-lease -> reload round trip: after
        // endLease() the unit must read back as VACANT with no active lease.
        val unitDao = FakeUnitDao(listOf(UnitEntity(id = 1, propertyId = 7, label = "A3", baseRentAmount = 850_000.0, status = UnitStatus.OCCUPIED)))
        val leaseDao = FakeLeaseDao(listOf(LeaseEntity(id = 10, unitId = 1, tenantId = 100, startDate = d, rentAmount = 850_000.0, dueDayOfPeriod = 22, status = LeaseStatus.ACTIVE)))
        val repo = PropertyRepository(
            FakePropertyDao(listOf(PropertyEntity(id = 7, name = "Kos Melati"))),
            unitDao,
            FakeRentalTypeDao(),
            leaseDao,
            FakeTenantDao(listOf(TenantEntity(id = 100, name = "Siti Rahayu", phone = "+62 812"))),
            FakeBillDao(mapOf(10L to listOf(BillEntity(id = 1, leaseId = 10, periodStart = d, periodEnd = d, dueDate = d, amount = 850_000.0, status = BillStatus.UNPAID)))),
            FakePaymentDao(), PropertyMapper(),
        )
        val leaseEnder = FakeLeaseEnder(leaseDao, unitDao)
        val vm = UnitDetailViewModel(dispatchers, GetUnitDetailUseCase(repo), leaseEnder, unitId = 1)
        advanceUntilIdle()

        vm.endLease(10)
        advanceUntilIdle()

        assertEquals(10L, leaseEnder.endedId)
        val detail = vm.state.value.detail
        assertTrue(detail is Resource.Success)
        assertEquals(UnitStatus.VACANT, detail.data.unit.status)
        assertNull(detail.data.activeLeaseId)
        assertNull(detail.data.tenant)
    }

    /** Mirrors LeaseRepository.endLease (tenants-impl): marks the lease ENDED and frees its unit. */
    private class FakeLeaseEnder(
        private val leaseDao: FakeLeaseDao,
        private val unitDao: FakeUnitDao,
    ) : com.rentzy.property_api.model.LeaseEnder {
        var endedId: Long? = null
        override suspend fun endLease(leaseId: Long) {
            endedId = leaseId
            val lease = leaseDao.getById(leaseId) ?: return
            leaseDao.upsert(lease.copy(status = LeaseStatus.ENDED))
            unitDao.getById(lease.unitId)?.let { unit ->
                if (unit.status != UnitStatus.VACANT) unitDao.upsert(unit.copy(status = UnitStatus.VACANT))
            }
        }
    }
}
