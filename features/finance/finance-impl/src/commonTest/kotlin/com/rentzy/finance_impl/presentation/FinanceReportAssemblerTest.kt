package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.IncomeLedgerItem
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceReportAssemblerTest {

    private val strings = FinanceStrings(AppLanguage.ID)
    private val summary = ReportSummary(income = 850_000.0, expense = 690_000.0, net = 160_000.0, categories = emptyList())

    private val ledger = ReportLedger(
        expenses = listOf(
            ExpenseListItem(id = 1, category = ExpenseCategory.UTILITIES, customLabel = null, propertyName = "Kos Melati", amount = 640_000.0, date = LocalDate(2026, 8, 4)),
            ExpenseListItem(id = 2, category = null, customLabel = "Kebersihan", propertyName = null, amount = 50_000.0, date = LocalDate(2026, 8, 25)),
        ),
        income = listOf(
            IncomeLedgerItem(date = LocalDate(2026, 8, 20), amount = 850_000.0, unitLabel = "Kamar A3", tenantName = "Siti", note = "Sewa Agustus"),
            IncomeLedgerItem(date = LocalDate(2026, 8, 1), amount = 10.0, unitLabel = "Kamar B1", tenantName = "Budi", note = "  "),
        ),
        propertyAddress = "Jl. Melati No. 14",
        propertyName = "Kos Melati",
    )

    private fun assemble() = FinanceReportAssembler.assemble(
        summary = summary,
        ledger = ledger,
        range = ReportRange(2026, 8),
        propertyName = "Kos Melati",
        printedLabel = "1 Sep 2026 · 09.41",
        strings = strings,
    )

    @Test
    fun merges_income_and_expense_sorted_by_date() {
        val report = assemble()
        assertEquals(
            listOf(LocalDate(2026, 8, 1), LocalDate(2026, 8, 4), LocalDate(2026, 8, 20), LocalDate(2026, 8, 25)),
            report.entries.map { it.date },
        )
        assertEquals(
            listOf(LedgerDirection.IN, LedgerDirection.OUT, LedgerDirection.IN, LedgerDirection.OUT),
            report.entries.map { it.direction },
        )
    }

    @Test
    fun localizes_labels() {
        val report = assemble()
        val rent = report.entries[2]
        assertEquals("Sewa Agustus", rent.description)
        assertEquals("Kamar A3 · Siti", rent.unitOrProperty)
        assertEquals("Sewa", rent.category)
        assertEquals("Pembayaran sewa", report.entries[0].description)   // blank note → default
        val utilities = report.entries[1]
        assertEquals("Listrik & air", utilities.description)
        assertEquals("Kos Melati", utilities.unitOrProperty)
        val custom = report.entries[3]
        assertEquals("Kebersihan", custom.category)
        assertEquals("Seluruh properti", custom.unitOrProperty)          // no property → general
    }

    @Test
    fun fills_meta() {
        val meta = assemble().meta
        assertEquals("Kos Melati", meta.propertyName)
        assertEquals("Jl. Melati No. 14", meta.propertyDetail)
        assertEquals("Agustus 2026", meta.periodLabel)
        assertEquals("1 Sep 2026 · 09.41", meta.printedLabel)
        assertEquals(4, meta.transactionCount)
    }
}
