package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPlannerTest {

    private val zone = TimeZone.UTC
    // "now" = 2026-08-01 00:00 UTC
    private val now = LocalDate(2026, 8, 1).atTime(0, 0).toInstant(zone)

    private fun config(
        billEnabled: Boolean = true,
        billOffsetDays: Int = 3,
        leaseEnabled: Boolean = true,
    ) = ReminderPlanner.Config(
        billEnabled = billEnabled,
        billOffsetDays = billOffsetDays,
        leaseEnabled = leaseEnabled,
        currencyCode = "IDR",
        strings = ReminderStrings(AppLanguage.EN),
    )

    private fun bill(id: Long, due: LocalDate) =
        ReminderPlanner.BillInput(id, 500_000.0, due, "Budi", "Kamar 3")

    private fun lease(id: Long, end: LocalDate) =
        ReminderPlanner.LeaseInput(id, end, "Sara", "Unit A")

    @Test fun schedules_bill_offset_days_before_due_at_9am() {
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(42, LocalDate(2026, 8, 20))), emptyList())
        assertEquals(1, out.size)
        assertEquals("bill-42", out[0].id)
        val expected = LocalDate(2026, 8, 17).atTime(9, 0).toInstant(zone).epochSeconds
        assertEquals(expected, out[0].atEpochSeconds)
    }

    @Test fun schedules_lease_30_days_before_end() {
        val out = ReminderPlanner.plan(now, zone, config(), emptyList(), listOf(lease(7, LocalDate(2026, 9, 30))))
        assertEquals(1, out.size)
        assertEquals("lease-7", out[0].id)
        val expected = LocalDate(2026, 8, 31).atTime(9, 0).toInstant(zone).epochSeconds
        assertEquals(expected, out[0].atEpochSeconds)
    }

    @Test fun skips_reminders_whose_fire_time_already_passed() {
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(1, LocalDate(2026, 8, 2))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun skips_reminders_beyond_the_90_day_horizon() {
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(1, LocalDate(2026, 12, 1))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun omits_bills_when_bill_reminders_disabled() {
        val out = ReminderPlanner.plan(now, zone, config(billEnabled = false), listOf(bill(1, LocalDate(2026, 8, 20))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun omits_leases_when_lease_reminders_disabled() {
        val out = ReminderPlanner.plan(now, zone, config(leaseEnabled = false), emptyList(), listOf(lease(1, LocalDate(2026, 8, 20))))
        assertTrue(out.isEmpty())
    }

    @Test fun caps_total_at_max_pending_keeping_earliest() {
        val bills = (1..80L).map { bill(it, LocalDate(2026, 8, 10).plusDays(it.toInt())) }
        val out = ReminderPlanner.plan(now, zone, config(), bills, emptyList())
        assertEquals(ReminderPlanner.MAX_PENDING, out.size)
        assertTrue(out.zipWithNext().all { (a, b) -> a.atEpochSeconds <= b.atEpochSeconds })
        // Fire date increases monotonically with bill id here, so the 60 kept must be
        // the earliest ids (1..60), not the latest — guards against a take()/takeLast() flip.
        assertEquals("bill-1", out.first().id)
        assertEquals("bill-60", out.last().id)
        assertTrue(out.none { it.id == "bill-61" || it.id == "bill-80" })
    }

    private fun LocalDate.plusDays(d: Int) =
        plus(d, DateTimeUnit.DAY)
}
