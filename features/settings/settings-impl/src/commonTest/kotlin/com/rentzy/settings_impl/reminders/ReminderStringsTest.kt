package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderStringsTest {
    @Test fun formats_short_date_in_indonesian() {
        val s = ReminderStrings(AppLanguage.ID)
        assertEquals("26 Agu 2026", s.shortDate(LocalDate(2026, 8, 26)))
    }

    @Test fun formats_short_date_in_english() {
        val s = ReminderStrings(AppLanguage.EN)
        assertEquals("26 Aug 2026", s.shortDate(LocalDate(2026, 8, 26)))
    }

    @Test fun bill_body_contains_tenant_unit_date_and_amount() {
        val s = ReminderStrings(AppLanguage.ID)
        val body = s.billBody("Budi", "Kamar 3", LocalDate(2026, 8, 26), "Rp 500.000")
        assertTrue(body.contains("Budi"))
        assertTrue(body.contains("Kamar 3"))
        assertTrue(body.contains("26 Agu 2026"))
        assertTrue(body.contains("Rp 500.000"))
    }

    @Test fun lease_body_contains_tenant_unit_and_date() {
        val s = ReminderStrings(AppLanguage.EN)
        val body = s.leaseBody("Sara", "Unit A", LocalDate(2026, 9, 1))
        assertTrue(body.contains("Sara"))
        assertTrue(body.contains("Unit A"))
        assertTrue(body.contains("1 Sep 2026"))
    }
}
