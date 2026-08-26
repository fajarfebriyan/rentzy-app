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
