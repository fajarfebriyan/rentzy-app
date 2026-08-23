package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PropertyStringsTest {

    private val id = PropertyStrings(AppLanguage.ID)
    private val en = PropertyStrings(AppLanguage.EN)

    @Test
    fun short_date_uses_localized_month_abbreviation() {
        assertEquals("22 Agu 2026", id.shortDate(LocalDate(2026, 8, 22)))
        assertEquals("22 Aug 2026", en.shortDate(LocalDate(2026, 8, 22)))
    }

    @Test
    fun bill_period_label_is_month_and_year() {
        assertEquals("Agu 2026", id.billPeriod(LocalDate(2026, 8, 1)))
    }

    @Test
    fun billing_period_with_due_day_reads_naturally() {
        assertEquals("Bulanan · tgl 22", id.billingPeriodWithDueDay(BillingPeriod.MONTHLY, 22))
        assertEquals("Monthly · day 22", en.billingPeriodWithDueDay(BillingPeriod.MONTHLY, 22))
    }

    @Test
    fun occupied_of_total_formats_counts() {
        assertEquals("10/12 terisi", id.occupiedOfTotal(10, 12))
    }

    @Test
    fun unit_short_badge_takes_trailing_token() {
        assertEquals("A3", id.unitShortBadge("Kamar A3"))
        assertEquals("B1", id.unitShortBadge("Ruko B1"))
        assertEquals("K", id.unitShortBadge("Kios"))
    }
}
