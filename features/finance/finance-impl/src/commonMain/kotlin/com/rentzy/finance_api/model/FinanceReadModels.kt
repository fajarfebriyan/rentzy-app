package com.rentzy.finance_api.model

import kotlinx.datetime.LocalDate

/** The five preset expense categories. Stable keys; labels localized in FinanceStrings.
 *  A custom category is stored as a literal string and carried via [ExpenseListItem.customLabel]. */
enum class ExpenseCategory { MAINTENANCE, UTILITIES, STAFF, TAX, OTHER }

/** One row on the expenses list (14). [category] null means a custom category ([customLabel] set). */
data class ExpenseListItem(
    val id: Long,
    val category: ExpenseCategory?,
    val customLabel: String?,
    val propertyName: String?,
    val amount: Double,
    val date: LocalDate,
)

/** An existing expense loaded back into the add/edit form. [category] null = custom
 *  ([customCategory] set). [date] is the original entry date, preserved across an edit. */
data class ExpenseFormData(
    val id: Long,
    val amount: Double,
    val category: ExpenseCategory?,
    val customCategory: String?,
    val propertyId: Long?,
    val date: LocalDate,
)

/** One bar in "Pengeluaran per kategori" (15). [isRemainder] = folded "Other" overflow bucket. */
data class CategoryBreakdown(
    val category: ExpenseCategory?,
    val customLabel: String?,
    val isRemainder: Boolean,
    val amount: Double,
    val pct: Float,        // 0f..1f, bar width relative to the largest bar
    val color: String,     // hex, e.g. "#FF3D6A"
)

/** The report summary shown on Laporan (15). net = income − expense. */
data class ReportSummary(
    val income: Double,
    val expense: Double,
    val net: Double,
    val categories: List<CategoryBreakdown>,
)

/** A property pickable in the expense form / report filter. */
data class FinancePropertyOption(val id: Long, val name: String)

/** The month a report covers (1..12). Stepped by the month picker on Laporan. */
data class ReportRange(val year: Int, val month: Int)

/** One rent payment for the report PDF's cash-book table (payment → lease → unit + tenant). */
data class IncomeLedgerItem(
    val date: LocalDate,
    val amount: Double,
    val unitLabel: String,
    val tenantName: String,
    val note: String?,
)

/** Raw rows behind a report PDF for one month + property filter. */
data class ReportLedger(
    val expenses: List<ExpenseListItem>,
    val income: List<IncomeLedgerItem>,
    /** The filtered property's address; null for "all properties" or a blank address. */
    val propertyAddress: String?,
    /** The filtered property's name; null for "all properties". */
    val propertyName: String?,
)

/** Whether a ledger line is money in or money out. */
enum class LedgerDirection { IN, OUT }

/** One row in the PDF's cash-book table. Labels are already localized by the assembler. */
data class LedgerEntry(
    val date: LocalDate,
    val description: String,
    val unitOrProperty: String,
    val category: String,
    val amount: Double,
    val direction: LedgerDirection,
)

/** Header/meta block of the report PDF. All fields already localized. */
data class FinanceReportMeta(
    val propertyName: String,      // a property's name, or "Seluruh properti"
    val propertyDetail: String?,   // address when a single property is filtered, else null
    val periodLabel: String,       // e.g. "Agustus 2026"
    val printedLabel: String,      // e.g. "1 Sep 2026 · 09.41"
    val transactionCount: Int,
)

/** Everything FinanceReportHtml needs to render one report. */
data class FinanceReport(
    val summary: ReportSummary,
    val entries: List<LedgerEntry>,
    val meta: FinanceReportMeta,
)
