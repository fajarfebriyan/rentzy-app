package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.property_impl.data.FakeBillDao
import com.rentzy.property_impl.data.FakeLeaseDao
import com.rentzy.property_impl.data.FakePaymentDao
import com.rentzy.property_impl.data.FakePropertyDao
import com.rentzy.property_impl.data.FakeRentalTypeDao
import com.rentzy.property_impl.data.FakeTenantDao
import com.rentzy.property_impl.data.FakeUnitDao
import com.rentzy.property_impl.data.PropertyMapper
import com.rentzy.property_impl.data.PropertyRepository
import com.rentzy.property_impl.domain.EnsureDefaultRentalTypesUseCase
import com.rentzy.property_impl.domain.GetUnitUseCase
import com.rentzy.property_impl.domain.ObserveRentalTypesUseCase
import com.rentzy.property_impl.domain.SaveRentalTypeUseCase
import com.rentzy.property_impl.domain.SaveUnitUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnitFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(fakeUnit: FakeUnitDao, rentalTypes: List<RentalTypeEntity> = emptyList(), unitId: Long = 0): Pair<UnitFormViewModel, FakeUnitDao> {
        val repo = PropertyRepository(
            FakePropertyDao(), fakeUnit, FakeRentalTypeDao(rentalTypes), FakeLeaseDao(), FakeTenantDao(), FakeBillDao(), FakePaymentDao(), PropertyMapper(),
        )
        return UnitFormViewModel(
            dispatchers,
            GetUnitUseCase(repo), SaveUnitUseCase(repo),
            ObserveRentalTypesUseCase(repo), SaveRentalTypeUseCase(repo), EnsureDefaultRentalTypesUseCase(repo),
            UnitFormViewModel.Args(propertyId = 7, unitId = unitId),
        ) to fakeUnit
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun saving_new_unit_parses_rent_and_upserts() = runTest(testDispatcher) {
        val (viewModel, fake) = vm(FakeUnitDao(), rentalTypes = listOf(RentalTypeEntity(id = 1, name = "Kamar Kos")))
        advanceUntilIdle()
        viewModel.onLabelChange("Kamar A9")
        viewModel.onRentChange("850000")
        viewModel.onSave()
        advanceUntilIdle()
        assertEquals("Kamar A9", fake.upserted?.label)
        assertEquals(850_000.0, fake.upserted?.baseRentAmount)
        assertEquals(7L, fake.upserted?.propertyId)
        assertTrue(viewModel.state.value.saved)
    }
}
