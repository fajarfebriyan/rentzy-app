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
import com.rentzy.property_impl.domain.ObservePropertyListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PropertyListViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = Dispatchers.Unconfined
    }

    private fun repo(properties: List<PropertyEntity>, units: List<UnitEntity>) = PropertyRepository(
        FakePropertyDao(properties), FakeUnitDao(units), FakeRentalTypeDao(),
        FakeLeaseDao(), FakeTenantDao(), FakeBillDao(), FakePaymentDao(), PropertyMapper(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun loads_properties_into_success_with_counts() = runTest(testDispatcher) {
        val repo = repo(
            listOf(PropertyEntity(id = 1, name = "Kos Melati")),
            listOf(
                UnitEntity(id = 1, propertyId = 1, label = "A1", status = UnitStatus.OCCUPIED),
                UnitEntity(id = 2, propertyId = 1, label = "A2", status = UnitStatus.VACANT),
            ),
        )
        val vm = PropertyListViewModel(dispatchers, ObservePropertyListUseCase(repo))
        advanceUntilIdle()
        val items = vm.state.value.items
        assertTrue(items is Resource.Success)
        assertEquals(2, items.data[0].unitCount)
        assertEquals(1, items.data[0].occupiedCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun empty_database_yields_empty_state() = runTest(testDispatcher) {
        val vm = PropertyListViewModel(dispatchers, ObservePropertyListUseCase(repo(emptyList(), emptyList())))
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Empty)
    }
}
