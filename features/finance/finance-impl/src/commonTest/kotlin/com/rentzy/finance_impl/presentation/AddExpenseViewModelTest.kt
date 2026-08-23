package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_impl.domain.AddExpenseUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AddExpenseViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(): Pair<AddExpenseViewModel, FakeExpenseDao> {
        val expenseDao = FakeExpenseDao()
        val repo = FinanceRepository(
            expenseDao, FakePaymentDao(),
            FakePropertyDao(listOf(PropertyEntity(id = 5, name = "Kos Melati"))),
            ExpenseMapper(), ReportBuilder(),
        )
        return AddExpenseViewModel(dispatchers, AddExpenseUseCase(repo), ObservePropertyOptionsUseCase(repo)) to expenseDao
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun cannot_save_without_amount() = runTest(testDispatcher) {
        val (vm, _) = vm()
        advanceUntilIdle()
        assertFalse(vm.state.value.canSave)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun saves_a_preset_category_expense() = runTest(testDispatcher) {
        val (vm, dao) = vm()
        advanceUntilIdle()
        vm.onAmountChange("450000")
        vm.onCategorySelect(ExpenseCategory.MAINTENANCE)
        assertTrue(vm.state.value.canSave)
        vm.onSave()
        advanceUntilIdle()
        val saved = dao.upserts.single()
        assertEquals("MAINTENANCE", saved.category)
        assertEquals(450_000.0, saved.amount)
        assertTrue(vm.state.value.saved)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun saves_a_custom_category_as_literal_text() = runTest(testDispatcher) {
        val (vm, dao) = vm()
        advanceUntilIdle()
        vm.onAmountChange("90000")
        vm.onCustomCategoryChange("Kebersihan")
        vm.onSave()
        advanceUntilIdle()
        assertEquals("Kebersihan", dao.upserts.single().category)
    }
}
