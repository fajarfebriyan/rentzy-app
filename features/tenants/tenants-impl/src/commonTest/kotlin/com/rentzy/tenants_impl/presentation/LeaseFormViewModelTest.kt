package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.dao.UnitOptionRow
import com.rentzy.database.entity.UnitEntity
import com.rentzy.tenants_impl.data.FakeBillRefresher
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.FakeUnitDao
import com.rentzy.tenants_impl.data.LeaseRepository
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LeaseFormViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    private fun vm(preselectUnitId: Long = 0): Triple<LeaseFormViewModel, FakeLeaseDao, FakeUnitDao> {
        val unit = UnitEntity(id = 4, propertyId = 1, label = "A2", rentalTypeId = null,
            baseRentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = UnitStatus.VACANT)
        val unitDao = FakeUnitDao(
            initial = listOf(unit),
            vacantOptions = listOf(UnitOptionRow(4, "A2", "Kos Melati", 850_000.0, BillingPeriod.MONTHLY)),
        )
        val leaseDao = FakeLeaseDao()
        val leaseRepo = LeaseRepository(leaseDao, unitDao, FakeBillRefresher())
        val tenantRepo = TenantRepository(FakeTenantDao(), FakeLeaseDao(), com.rentzy.tenants_impl.data.FakeUnitDao(), TenantMapper())
        val vm = LeaseFormViewModel(
            dispatchers,
            ObserveVacantUnitsUseCase(leaseRepo),
            ObserveTenantOptionsUseCase(tenantRepo),
            CreateLeaseUseCase(leaseRepo),
            preselectUnitId,
        )
        return Triple(vm, leaseDao, unitDao)
    }

    @Test
    fun preselected_unit_prefills_rent_and_period() = runTest {
        val (vm, _, _) = vm(preselectUnitId = 4)
        advanceUntilIdle()
        assertEquals(4, vm.state.value.unitId)
        assertEquals("850000", vm.state.value.rentText)
        assertEquals(BillingPeriod.MONTHLY, vm.state.value.period)
    }

    @Test
    fun save_creates_active_lease_and_occupies_unit() = runTest {
        val (vm, leaseDao, unitDao) = vm(preselectUnitId = 4)
        advanceUntilIdle()
        vm.onTenantSelected(1)
        vm.onSave()
        advanceUntilIdle()
        assertTrue(vm.state.value.saved)
        assertEquals(1, leaseDao.upserts.count { it.status.name == "ACTIVE" })
        assertEquals(UnitStatus.OCCUPIED, unitDao.units[4]!!.status)
    }
}
