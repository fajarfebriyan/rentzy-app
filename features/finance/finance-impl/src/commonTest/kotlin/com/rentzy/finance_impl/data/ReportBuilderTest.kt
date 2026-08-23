package com.rentzy.finance_impl.data

import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.finance_api.model.ExpenseCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportBuilderTest {
    private val builder = ReportBuilder()

    @Test fun net_is_income_minus_expense() {
        val summary = builder.build(income = 18_400_000.0, expenseTotal = 2_720_000.0, categoryRows = emptyList())
        assertEquals(18_400_000.0, summary.income)
        assertEquals(2_720_000.0, summary.expense)
        assertEquals(15_680_000.0, summary.net)
    }

    @Test fun categories_sort_descending_with_pct_relative_to_largest() {
        val rows = listOf(
            CategoryTotalRow("UTILITIES", 500_000.0),
            CategoryTotalRow("MAINTENANCE", 2_000_000.0),
        )
        val cats = builder.build(0.0, 2_500_000.0, rows).categories
        assertEquals(ExpenseCategory.MAINTENANCE, cats[0].category)
        assertEquals(1f, cats[0].pct)                 // largest → full width
        assertEquals(0.25f, cats[1].pct)              // 500k / 2,000k
    }

    @Test fun custom_category_string_is_carried_through() {
        val cats = builder.build(0.0, 100_000.0, listOf(CategoryTotalRow("Kebersihan", 100_000.0))).categories
        assertEquals(null, cats[0].category)
        assertEquals("Kebersihan", cats[0].customLabel)
    }

    @Test fun preset_and_custom_categories_group_side_by_side() {
        val rows = listOf(
            CategoryTotalRow("MAINTENANCE", 3_000_000.0),
            CategoryTotalRow("Kebersihan", 1_000_000.0),
        )
        val cats = builder.build(0.0, 4_000_000.0, rows).categories
        assertEquals(2, cats.size)
        assertEquals(ExpenseCategory.MAINTENANCE, cats[0].category)
        assertEquals(null, cats[0].customLabel)
        assertEquals(null, cats[1].category)
        assertEquals("Kebersihan", cats[1].customLabel)
        assertEquals(1_000_000.0 / 3_000_000.0, cats[1].pct.toDouble(), 0.001)
    }

    @Test fun overflow_beyond_six_folds_into_a_remainder_bucket() {
        val rows = (1..8).map { CategoryTotalRow("C$it", it * 1_000.0) }  // 8 distinct customs
        val cats = builder.build(0.0, rows.sumOf { it.total }, rows).categories
        assertEquals(7, cats.size)                    // 6 shown + 1 remainder
        assertTrue(cats.last().isRemainder)
        // remainder = the two smallest (1000 + 2000)
        assertEquals(3_000.0, cats.last().amount)
        assertFalse(cats.first().isRemainder)
    }

    @Test fun empty_input_yields_no_categories() {
        assertTrue(builder.build(0.0, 0.0, emptyList()).categories.isEmpty())
    }
}
