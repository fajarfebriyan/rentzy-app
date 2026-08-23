package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.ObserveMonthExpensesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExpensesViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun repo(expenses: List<ExpenseEntity>) = FinanceRepository(
        expenseDao = FakeExpenseDao(monthExpenses = expenses),
        paymentDao = FakePaymentDao(),
        propertyDao = FakePropertyDao(listOf(PropertyEntity(id = 5, name = "Kos Melati"))),
        mapper = ExpenseMapper(),
        reportBuilder = ReportBuilder(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun surfaces_month_expenses_and_sums_the_total() = runTest(testDispatcher) {
        val expenses = listOf(
            ExpenseEntity(id = 1, propertyId = 5, category = "MAINTENANCE", amount = 450_000.0, date = LocalDate(2026, 8, 3)),
            ExpenseEntity(id = 2, propertyId = 5, category = "TAX", amount = 270_000.0, date = LocalDate(2026, 8, 9)),
        )
        val vm = ExpensesViewModel(dispatchers, ObserveMonthExpensesUseCase(repo(expenses)))
        advanceUntilIdle()
        val items = vm.state.value.items
        assertTrue(items is Resource.Success)
        assertEquals(2, items.data.size)
        assertEquals(720_000.0, vm.state.value.monthTotal)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun empty_month_reports_empty() = runTest(testDispatcher) {
        val vm = ExpensesViewModel(dispatchers, ObserveMonthExpensesUseCase(repo(emptyList())))
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Empty)
    }
}
