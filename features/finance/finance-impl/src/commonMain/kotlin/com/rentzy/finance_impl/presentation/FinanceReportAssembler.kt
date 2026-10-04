package com.rentzy.finance_impl.presentation

import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.FinanceReportMeta
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.LedgerEntry
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary

/** Pure: turns the month's raw ledger into a localized [FinanceReport] for FinanceReportHtml. */
object FinanceReportAssembler {

    fun assemble(
        summary: ReportSummary,
        ledger: ReportLedger,
        range: ReportRange,
        propertyName: String,
        printedLabel: String,
        strings: FinanceStrings,
    ): FinanceReport {
        val income = ledger.income.map { r ->
            LedgerEntry(
                date = r.date,
                description = r.note?.takeIf { it.isNotBlank() } ?: strings.rentPayment,
                unitOrProperty = "${r.unitLabel} · ${r.tenantName}",
                category = strings.rentCategory,
                amount = r.amount,
                direction = LedgerDirection.IN,
            )
        }
        val expenses = ledger.expenses.map { e ->
            val label = strings.categoryLabel(e)
            LedgerEntry(
                date = e.date,
                description = label,
                unitOrProperty = e.propertyName ?: strings.allPropertiesLong,
                category = label,
                amount = e.amount,
                direction = LedgerDirection.OUT,
            )
        }
        // Stable sort: same-day rows keep income before expense.
        val entries = (income + expenses).sortedBy { it.date }
        return FinanceReport(
            summary = summary,
            entries = entries,
            meta = FinanceReportMeta(
                propertyName = propertyName,
                propertyDetail = ledger.propertyAddress,
                periodLabel = strings.monthYear(range),
                printedLabel = printedLabel,
                transactionCount = entries.size,
            ),
        )
    }
}
