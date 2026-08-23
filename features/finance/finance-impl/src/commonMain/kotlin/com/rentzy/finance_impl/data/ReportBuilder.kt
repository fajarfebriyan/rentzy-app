package com.rentzy.finance_impl.data

import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.finance_api.model.CategoryBreakdown
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ReportSummary

/** Pure assembler: turns aggregates into a [ReportSummary] for the Laporan screen. */
class ReportBuilder {

    fun build(income: Double, expenseTotal: Double, categoryRows: List<CategoryTotalRow>): ReportSummary {
        val sorted = categoryRows
            .filter { it.total > 0.0 }
            .sortedByDescending { it.total }

        val shown = sorted.take(MAX_BARS)
        val overflow = sorted.drop(MAX_BARS)
        val remainderAmount = overflow.sumOf { it.total }

        val amounts = buildList {
            addAll(shown.map { it.total })
            if (remainderAmount > 0.0) add(remainderAmount)
        }
        val max = amounts.maxOrNull() ?: 0.0

        val bars = buildList {
            shown.forEachIndexed { index, row ->
                val preset = ExpenseCategory.entries.firstOrNull { it.name == row.category }
                add(
                    CategoryBreakdown(
                        category = preset,
                        customLabel = if (preset == null) row.category else null,
                        isRemainder = false,
                        amount = row.total,
                        pct = pctOf(row.total, max),
                        color = PALETTE[index % PALETTE.size],
                    ),
                )
            }
            if (remainderAmount > 0.0) {
                add(
                    CategoryBreakdown(
                        category = null,
                        customLabel = null,
                        isRemainder = true,
                        amount = remainderAmount,
                        pct = pctOf(remainderAmount, max),
                        color = REMAINDER_COLOR,
                    ),
                )
            }
        }

        return ReportSummary(
            income = income,
            expense = expenseTotal,
            net = income - expenseTotal,
            categories = bars,
        )
    }

    private fun pctOf(amount: Double, max: Double): Float =
        if (max <= 0.0) 0f else (amount / max).toFloat()

    private companion object {
        const val MAX_BARS = 6
        val PALETTE = listOf("#FF3D6A", "#F59E0B", "#3B82F6", "#10B981", "#8B5CF6", "#EC4899")
        const val REMAINDER_COLOR = "#9A9AA2"
    }
}
