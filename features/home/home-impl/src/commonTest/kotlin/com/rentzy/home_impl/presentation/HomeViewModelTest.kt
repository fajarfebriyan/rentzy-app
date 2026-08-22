package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_impl.data.FakeBillDao
import com.rentzy.home_impl.data.FakeExpenseDao
import com.rentzy.home_impl.data.FakeLeaseDao
import com.rentzy.home_impl.data.FakePaymentDao
import com.rentzy.home_impl.data.FakeUnitDao
import com.rentzy.home_impl.data.HomeRepository
import com.rentzy.home_impl.data.UpcomingBillMapper
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = Dispatchers.Unconfined
    }

    private fun repository() = HomeRepository(
        com.rentzy.home_impl.data.FakePropertyDao(total = 2),
        FakePaymentDao(),
        FakeExpenseDao(),
        FakeUnitDao(total = 22, occupied = 18),
        FakeBillDao(
            outstanding = 4_350_000.0,
            overdue = 3,
            upcoming = listOf(
                UpcomingBillRow(1, 850_000.0, "2026-08-27", "UNPAID", "Siti Rahayu", "Kamar A3"),
            ),
        ),
        FakeLeaseDao(),
        UpcomingBillMapper(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun loads_summary_and_bills_into_success() = runTest(testDispatcher) {
        val repo = repository()
        val viewModel = HomeViewModel(
            dispatchers = dispatchers,
            getDashboardSummary = GetDashboardSummaryUseCase(repo),
            getUpcomingBills = GetUpcomingBillsUseCase(repo),
        )
        advanceUntilIdle()

        val summary = viewModel.state.value.summary
        val bills = viewModel.state.value.upcomingBills
        assertTrue(summary is Resource.Success)
        assertEquals(3, summary.data.overdueBillCount)
        assertTrue(bills is Resource.Success)
        assertEquals(1, bills.data.size)
    }
}
