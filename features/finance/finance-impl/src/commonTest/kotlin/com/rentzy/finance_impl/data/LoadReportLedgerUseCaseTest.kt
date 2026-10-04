package com.rentzy.finance_impl.data

import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_impl.domain.LoadReportLedgerUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LoadReportLedgerUseCaseTest {

    private val properties = listOf(
        PropertyEntity(id = 1, name = "Kos Melati", address = "Jl. Melati No. 14"),
        PropertyEntity(id = 2, name = "Kos Mawar", address = ""),
    )
    private val expenses = listOf(
        ExpenseEntity(id = 10, propertyId = 1, category = "UTILITIES", amount = 640_000.0, date = LocalDate(2026, 8, 4)),
        ExpenseEntity(id = 11, propertyId = 2, category = "TAX", amount = 100_000.0, date = LocalDate(2026, 8, 5)),
        ExpenseEntity(id = 12, propertyId = null, category = "Kebersihan", amount = 50_000.0, date = LocalDate(2026, 8, 6)),
    )
    private val allRow = PaymentLedgerRow(LocalDate(2026, 8, 20), 850_000.0, "Kamar A3", "Siti", "Sewa Agustus")
    private val melatiRow = PaymentLedgerRow(LocalDate(2026, 8, 21), 900_000.0, "Kamar B1", "Budi", null)

    private fun useCase() = LoadReportLedgerUseCase(
        FinanceRepository(
            expenseDao = FakeExpenseDao(monthExpenses = expenses),
            paymentDao = FakePaymentDao(ledger = listOf(allRow), propertyLedger = listOf(melatiRow)),
            propertyDao = FakePropertyDao(properties),
            mapper = ExpenseMapper(),
            reportBuilder = ReportBuilder(),
        ),
    )

    @Test
    fun all_properties_returns_every_expense_and_income_row_and_no_address() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = null))

        assertEquals(listOf(10L, 11L, 12L), ledger.expenses.map { it.id }.sorted())
        assertEquals("Kos Melati", ledger.expenses.first { it.id == 10L }.propertyName)
        assertEquals(ExpenseCategory.UTILITIES, ledger.expenses.first { it.id == 10L }.category)
        assertEquals(listOf("Kamar A3"), ledger.income.map { it.unitLabel })
        assertEquals("Sewa Agustus", ledger.income.single().note)
        assertNull(ledger.propertyAddress)
        assertNull(ledger.propertyName)
    }

    @Test
    fun a_selected_property_narrows_expenses_and_income_and_carries_its_address() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = 1))

        assertEquals(listOf(10L), ledger.expenses.map { it.id })
        assertEquals(listOf("Kamar B1"), ledger.income.map { it.unitLabel })
        assertEquals("Jl. Melati No. 14", ledger.propertyAddress)
        assertEquals("Kos Melati", ledger.propertyName)
    }

    @Test
    fun a_blank_property_address_becomes_null() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = 2))
        assertNull(ledger.propertyAddress)
    }
}
