package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.entity.PropertyEntity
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
import com.rentzy.property_impl.domain.SavePropertyUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PropertyFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun repo(fakeProperty: FakePropertyDao) = PropertyRepository(
        fakeProperty, FakeUnitDao(), FakeRentalTypeDao(), FakeLeaseDao(), FakeTenantDao(), FakeBillDao(), FakePaymentDao(), PropertyMapper(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun saving_new_property_upserts_and_sets_saved() = runTest(testDispatcher) {
        val fake = FakePropertyDao()
        val repo = repo(fake)
        val vm = PropertyFormViewModel(dispatchers, GetPropertyUseCase(repo), SavePropertyUseCase(repo), propertyId = 0)
        vm.onNameChange("Kos Baru")
        vm.onAddressChange("Jl. Baru")
        vm.onSave()
        advanceUntilIdle()
        assertEquals("Kos Baru", fake.upserted?.name)
        assertTrue(vm.state.value.saved)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun editing_loads_existing_property() = runTest(testDispatcher) {
        val repo = repo(FakePropertyDao(listOf(PropertyEntity(id = 5, name = "Kos Lama", address = "Jl. Lama"))))
        val vm = PropertyFormViewModel(dispatchers, GetPropertyUseCase(repo), SavePropertyUseCase(repo), propertyId = 5)
        advanceUntilIdle()
        assertEquals("Kos Lama", vm.state.value.name)
        assertTrue(vm.state.value.isEditing)
    }
}
