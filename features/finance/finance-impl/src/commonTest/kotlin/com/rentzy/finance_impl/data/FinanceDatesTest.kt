package com.rentzy.finance_impl.data

import com.rentzy.finance_api.model.ReportRange
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceDatesTest {

    @Test fun bounds_span_a_31_day_month() {
        val (start, end) = FinanceDates.monthBounds(ReportRange(2026, 8))
        assertEquals(LocalDate(2026, 8, 1), start)
        assertEquals(LocalDate(2026, 8, 31), end)
    }

    @Test fun bounds_span_february_in_a_leap_year() {
        val (start, end) = FinanceDates.monthBounds(ReportRange(2028, 2))
        assertEquals(LocalDate(2028, 2, 1), start)
        assertEquals(LocalDate(2028, 2, 29), end)
    }

    @Test fun prev_and_next_wrap_across_year_boundaries() {
        assertEquals(ReportRange(2025, 12), FinanceDates.prev(ReportRange(2026, 1)))
        assertEquals(ReportRange(2027, 1), FinanceDates.next(ReportRange(2026, 12)))
    }
}
