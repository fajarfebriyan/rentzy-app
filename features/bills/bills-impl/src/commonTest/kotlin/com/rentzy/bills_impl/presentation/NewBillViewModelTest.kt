package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillSource
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import com.rentzy.database.dao.LeaseOptionRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewBillViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(preselect: Long = 0L): Pair<NewBillViewModel, FakeBillDao> {
        val billDao = FakeBillDao()
        val repo = BillRepository(billDao, FakePaymentDao(),
            FakeLeaseDao(options = listOf(LeaseOptionRow(3, "Andi", "Ruko 2B"))),
            BillMapper(), BillScheduleGenerator())
        return NewBillViewModel(dispatchers, ObserveLeaseOptionsUseCase(repo),
            CreateManualBillUseCase(repo), preselectedLeaseId = preselect) to billDao
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_lease_options() = runTest(testDispatcher) {
        val (vm, _) = vm()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.leaseOptions.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun preselected_lease_is_applied() = runTest(testDispatcher) {
        val (vm, _) = vm(preselect = 3)
        advanceUntilIdle()
        assertEquals(3L, vm.state.value.leaseId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun save_creates_manual_bill() = runTest(testDispatcher) {
        val (vm, billDao) = vm(preselect = 3)
        advanceUntilIdle()
        vm.onDescriptionChange("Denda")
        vm.onAmountChange("150000")
        vm.onDueDateChange(LocalDate(2026, 8, 25))
        vm.onPeriodChange(LocalDate(2026, 8, 1))
        vm.onSave()
        advanceUntilIdle()
        val saved = billDao.upserts.single()
        assertEquals(BillSource.MANUAL, saved.source)
        assertEquals("Denda", saved.description)
        assertEquals(LocalDate(2026, 8, 31), saved.periodEnd)
        assertTrue(vm.state.value.saved)
    }
}
