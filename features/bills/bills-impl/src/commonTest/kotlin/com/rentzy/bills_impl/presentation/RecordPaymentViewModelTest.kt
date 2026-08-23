package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecordPaymentViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun setup(): Pair<BillsRepoBundle, BillEntity> {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.UNPAID)
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 850_000.0, status = LeaseStatus.ACTIVE)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao()
        val repo = BillRepository(billDao, paymentDao, FakeLeaseDao(active = listOf(lease)),
            BillMapper(), BillScheduleGenerator())
        return BillsRepoBundle(repo, billDao, paymentDao) to bill
    }

    class BillsRepoBundle(val repo: BillRepository, val billDao: FakeBillDao, val paymentDao: FakePaymentDao)

    private fun vm(b: BillsRepoBundle) = RecordPaymentViewModel(
        dispatchers, GetPaymentTargetUseCase(b.repo), RecordPaymentUseCase(b.repo), billId = 7,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_target_and_computes_remaining_after() = runTest(testDispatcher) {
        val (b, _) = setup()
        val vm = vm(b)
        advanceUntilIdle()
        vm.onAmountChange("450000")
        assertEquals(850_000.0, vm.state.value.target!!.amount)
        assertEquals(400_000.0, vm.state.value.remainingAfter)
        assertTrue(vm.state.value.canSave)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun save_records_payment_and_sets_saved() = runTest(testDispatcher) {
        val (b, _) = setup()
        val vm = vm(b)
        advanceUntilIdle()
        vm.onAmountChange("450000")
        vm.onSave()
        advanceUntilIdle()
        assertEquals(450_000.0, b.paymentDao.upserts.single().amount)
        assertEquals(BillStatus.PARTIAL, b.billDao.bills[7]!!.status)
        assertTrue(vm.state.value.saved)
    }
}
