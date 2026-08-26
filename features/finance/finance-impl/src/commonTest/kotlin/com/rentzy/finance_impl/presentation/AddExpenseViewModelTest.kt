package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_impl.domain.DeleteExpenseUseCase
import com.rentzy.finance_impl.domain.GetExpenseUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_impl.domain.SaveExpenseUseCase
import kotlinx.datetime.LocalDate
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

    private fun vm(
        expenseId: Long = 0,
        stored: List<ExpenseEntity> = emptyList(),
    ): Pair<AddExpenseViewModel, FakeExpenseDao> {
        val expenseDao = FakeExpenseDao(stored = stored)
        val repo = FinanceRepository(
            expenseDao, FakePaymentDao(),
            FakePropertyDao(listOf(PropertyEntity(id = 5, name = "Kos Melati"))),
            ExpenseMapper(), ReportBuilder(),
        )
        return AddExpenseViewModel(
            dispatchers,
            SaveExpenseUseCase(repo),
            ObservePropertyOptionsUseCase(repo),
            GetExpenseUseCase(repo),
            DeleteExpenseUseCase(repo),
            expenseId,
        ) to expenseDao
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

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_an_existing_expense_into_the_form() = runTest(testDispatcher) {
        val existing = ExpenseEntity(id = 7, propertyId = 5, category = "UTILITIES",
            amount = 120_000.0, date = LocalDate(2026, 3, 4))
        val (vm, _) = vm(expenseId = 7, stored = listOf(existing))
        advanceUntilIdle()
        val s = vm.state.value
        assertTrue(s.isEditing)
        assertEquals("120000", s.amountText)
        assertEquals(ExpenseCategory.UTILITIES, s.category)
        assertEquals(5L, s.propertyId)
        assertEquals(LocalDate(2026, 3, 4), s.date)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun editing_updates_in_place_keeping_id_and_date() = runTest(testDispatcher) {
        val existing = ExpenseEntity(id = 7, propertyId = 5, category = "UTILITIES",
            amount = 120_000.0, date = LocalDate(2026, 3, 4))
        val (vm, dao) = vm(expenseId = 7, stored = listOf(existing))
        advanceUntilIdle()
        vm.onAmountChange("150000")
        vm.onSave()
        advanceUntilIdle()
        val saved = dao.upserts.single()
        assertEquals(7L, saved.id)                       // updates the same row
        assertEquals(150_000.0, saved.amount)
        assertEquals(LocalDate(2026, 3, 4), saved.date)  // original date preserved
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun deleting_removes_the_expense_and_dismisses() = runTest(testDispatcher) {
        val existing = ExpenseEntity(id = 7, propertyId = 5, category = "UTILITIES",
            amount = 120_000.0, date = LocalDate(2026, 3, 4))
        val (vm, dao) = vm(expenseId = 7, stored = listOf(existing))
        advanceUntilIdle()
        vm.onDeleteClick()
        assertTrue(vm.state.value.showDeleteConfirm)
        vm.onConfirmDelete()
        advanceUntilIdle()
        assertEquals(7L, dao.deletes.single().id)
        assertTrue(vm.state.value.deleted)
    }
}
