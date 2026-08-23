package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm() = ReportsViewModel(
        dispatchers,
        BuildReportUseCase(
            FinanceRepository(
                FakeExpenseDao(
                    expenseTotal = 2_720_000.0,
                    categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
                ),
                FakePaymentDao(income = 18_400_000.0),
                FakePropertyDao(),
                ExpenseMapper(), ReportBuilder(),
            ),
        ),
        ObservePropertyOptionsUseCase(
            FinanceRepository(
                FakeExpenseDao(), FakePaymentDao(), FakePropertyDao(),
                ExpenseMapper(), ReportBuilder(),
            ),
        ),
        initialMonth = ReportRange(2026, 8),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_report_with_net() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val report = vm.state.value.report
        assertTrue(report is Resource.Success)
        assertEquals(15_680_000.0, report.data.net)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun stepping_the_month_reloads() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onPrevMonth()
        advanceUntilIdle()
        assertEquals(ReportRange(2026, 7), vm.state.value.range)
        assertTrue(vm.state.value.report is Resource.Success)
    }
}
