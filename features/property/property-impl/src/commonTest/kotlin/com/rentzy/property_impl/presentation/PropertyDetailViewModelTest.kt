package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.entity.PropertyEntity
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
import com.rentzy.property_impl.domain.GetPropertyUseCase
import com.rentzy.property_impl.domain.ObserveUnitListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PropertyDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun repo() = PropertyRepository(
        FakePropertyDao(listOf(PropertyEntity(id = 7, name = "Kos Melati", address = "Jl. Melati"))),
        FakeUnitDao(listOf(
            UnitEntity(id = 1, propertyId = 7, label = "A1", status = UnitStatus.OCCUPIED),
            UnitEntity(id = 2, propertyId = 7, label = "A2", status = UnitStatus.VACANT),
        )),
        FakeRentalTypeDao(), FakeLeaseDao(), FakeTenantDao(), FakeBillDao(), FakePaymentDao(), PropertyMapper(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun loads_property_header_and_units() = runTest(testDispatcher) {
        val repo = repo()
        val vm = PropertyDetailViewModel(dispatchers, ObserveUnitListUseCase(repo), GetPropertyUseCase(repo), propertyId = 7)
        advanceUntilIdle()
        assertEquals("Kos Melati", vm.state.value.property?.name)
        val units = vm.state.value.units
        assertTrue(units is Resource.Success)
        assertEquals(2, units.data.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun filter_narrows_visible_units() = runTest(testDispatcher) {
        val repo = repo()
        val vm = PropertyDetailViewModel(dispatchers, ObserveUnitListUseCase(repo), GetPropertyUseCase(repo), propertyId = 7)
        advanceUntilIdle()
        vm.onFilterChange(UnitFilter.VACANT)
        assertEquals(UnitFilter.VACANT, vm.state.value.filter)
    }
}
