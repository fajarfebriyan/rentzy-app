package com.rentzy.finance_impl.data

import com.rentzy.finance_api.model.ReportRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Pure month arithmetic for the Finance feature. */
object FinanceDates {

    /** Inclusive [firstOfMonth, lastOfMonth] for [range]. */
    fun monthBounds(range: ReportRange): Pair<LocalDate, LocalDate> {
        val start = LocalDate(range.year, range.month, 1)
        val nextMonth = if (range.month == 12) {
            LocalDate(range.year + 1, 1, 1)
        } else {
            LocalDate(range.year, range.month + 1, 1)
        }
        val end = nextMonth.minus(1, DateTimeUnit.DAY)
        return start to end
    }

    fun prev(range: ReportRange): ReportRange =
        if (range.month == 1) ReportRange(range.year - 1, 12) else ReportRange(range.year, range.month - 1)

    fun next(range: ReportRange): ReportRange =
        if (range.month == 12) ReportRange(range.year + 1, 1) else ReportRange(range.year, range.month + 1)

    /** The current calendar month in the device time zone. */
    fun currentMonth(): ReportRange {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        return ReportRange(today.year, today.monthNumber)
    }
}
