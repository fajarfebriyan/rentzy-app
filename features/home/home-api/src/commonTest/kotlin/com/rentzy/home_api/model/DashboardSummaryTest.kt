package com.rentzy.home_api.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardSummaryTest {

    @Test
    fun net_is_income_minus_expense() {
        val s = DashboardSummary(totalIncomeThisMonth = 1000.0, totalExpenseThisMonth = 400.0)
        assertEquals(600.0, s.netThisMonth)
    }

    @Test
    fun trend_ratio_is_null_when_no_previous_month() {
        val s = DashboardSummary(totalIncomeThisMonth = 1000.0, prevMonthIncome = 0.0)
        assertNull(s.incomeTrendRatio)
    }

    @Test
    fun trend_ratio_computes_growth() {
        val s = DashboardSummary(totalIncomeThisMonth = 1120.0, prevMonthIncome = 1000.0)
        assertEquals(0.12f, s.incomeTrendRatio)
    }

    @Test
    fun occupancy_ratio_is_zero_with_no_units() {
        assertEquals(0f, DashboardSummary(totalUnits = 0).occupancyRatio)
    }
}
