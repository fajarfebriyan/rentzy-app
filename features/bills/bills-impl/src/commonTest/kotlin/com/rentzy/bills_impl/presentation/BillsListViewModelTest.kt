package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.DeleteBillUseCase
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import com.rentzy.database.dao.BillListRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BillsListViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = Dispatchers.Unconfined
    }

    private fun row(id: Long, status: BillStatus) = BillListRow(
        billId = id, leaseId = 1, tenantName = "T$id", unitLabel = "A$id", propertyName = "P$id", phone = "0812",
        amount = 100.0, paid = 0.0, status = status,
        periodStart = LocalDate(2026, 8, 1), dueDate = LocalDate(2026, 8, 5), description = null,
    )

    private fun vm(rows: List<BillListRow>): BillsListViewModel {
        val repo = BillRepository(FakeBillDao(listRows = rows), FakePaymentDao(), FakeLeaseDao(),
            BillMapper(), BillScheduleGenerator())
        return BillsListViewModel(
            dispatchers, ObserveBillsUseCase(repo), RefreshBillsUseCase(repo), DeleteBillUseCase(repo),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_bills_into_success() = runTest(testDispatcher) {
        val vm = vm(listOf(row(1, BillStatus.UNPAID), row(2, BillStatus.LATE)))
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Success)
        assertEquals(2, vm.state.value.visible.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun filter_late_shows_only_late() = runTest(testDispatcher) {
        val vm = vm(listOf(row(1, BillStatus.UNPAID), row(2, BillStatus.LATE)))
        advanceUntilIdle()
        vm.onFilterChange(BillFilter.LATE)
        assertEquals(listOf(2L), vm.state.value.visible.map { it.id })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun empty_yields_empty_state() = runTest(testDispatcher) {
        val vm = vm(emptyList())
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Empty)
    }
}
