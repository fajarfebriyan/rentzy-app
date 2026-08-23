package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.entity.LeaseEntity
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BillScheduleGeneratorTest {

    private val gen = BillScheduleGenerator()

    private fun lease(
        id: Long = 1,
        start: LocalDate,
        period: BillingPeriod = BillingPeriod.MONTHLY,
        dueDay: Int = 5,
        rent: Double = 1_000_000.0,
        end: LocalDate? = null,
    ) = LeaseEntity(
        id = id, unitId = 1, tenantId = 1, startDate = start, endDate = end,
        rentAmount = rent, billingPeriod = period, dueDayOfPeriod = dueDay,
        status = LeaseStatus.ACTIVE,
    )

    @Test
    fun monthly_generates_one_bill_per_period_up_to_and_including_current() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 6, 1)),
            today = LocalDate(2026, 8, 15),
            existingPeriodStarts = emptySet(),
        )
        // Jun, Jul, Aug
        assertEquals(3, bills.size)
        assertEquals(listOf(LocalDate(2026, 6, 1), LocalDate(2026, 7, 1), LocalDate(2026, 8, 1)), bills.map { it.periodStart })
        val jun = bills.first()
        assertEquals(LocalDate(2026, 6, 5), jun.dueDate)            // dueDay applied
        assertEquals(LocalDate(2026, 6, 30), jun.periodEnd)         // period end = last day
        assertEquals(1_000_000.0, jun.amount)
        assertEquals(BillStatus.UNPAID, jun.status)
        assertEquals(BillSource.AUTO, jun.source)
        assertEquals(1L, jun.leaseId)
    }

    @Test
    fun skips_periods_that_already_have_a_bill() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 6, 1)),
            today = LocalDate(2026, 8, 15),
            existingPeriodStarts = setOf(LocalDate(2026, 6, 1), LocalDate(2026, 7, 1)),
        )
        assertEquals(listOf(LocalDate(2026, 8, 1)), bills.map { it.periodStart })
    }

    @Test
    fun due_day_is_clamped_to_month_length() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 2, 1), dueDay = 31),
            today = LocalDate(2026, 2, 10),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(LocalDate(2026, 2, 28), bills.single().dueDate)
    }

    @Test
    fun yearly_steps_by_year() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2024, 1, 10), period = BillingPeriod.YEARLY, dueDay = 10),
            today = LocalDate(2026, 6, 1),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(listOf(LocalDate(2024, 1, 10), LocalDate(2025, 1, 10), LocalDate(2026, 1, 10)), bills.map { it.periodStart })
    }

    @Test
    fun does_not_duplicate_a_period_already_billed_on_a_different_day() {
        // Regression: the seeder writes a month's bill on the 1st, but the lease's schedule
        // day is the 22nd. Those are the SAME billing period — the generator must not add a
        // second bill for that month (idempotency is per period, not per exact start date).
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 2, 22), dueDay = 22),
            today = LocalDate(2026, 4, 25),
            existingPeriodStarts = setOf(
                LocalDate(2026, 2, 1), // Feb bill seeded on the 1st
                LocalDate(2026, 3, 1), // Mar bill seeded on the 1st
                LocalDate(2026, 4, 1), // Apr bill seeded on the 1st
            ),
        )
        assertTrue(bills.isEmpty(), "expected no duplicate months, got ${bills.map { it.periodStart }}")
    }

    @Test
    fun yearly_dedupes_by_calendar_year_regardless_of_day() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2025, 3, 10), period = BillingPeriod.YEARLY, dueDay = 10),
            today = LocalDate(2026, 6, 1),
            existingPeriodStarts = setOf(LocalDate(2025, 1, 1), LocalDate(2026, 1, 1)),
        )
        assertTrue(bills.isEmpty(), "expected no duplicate years, got ${bills.map { it.periodStart }}")
    }

    @Test
    fun custom_period_generates_nothing() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 1, 1), period = BillingPeriod.CUSTOM),
            today = LocalDate(2026, 8, 1),
            existingPeriodStarts = emptySet(),
        )
        assertTrue(bills.isEmpty())
    }

    @Test
    fun stops_at_lease_end_date() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 1, 1), end = LocalDate(2026, 3, 15)),
            today = LocalDate(2026, 8, 1),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(listOf(LocalDate(2026, 1, 1), LocalDate(2026, 2, 1), LocalDate(2026, 3, 1)), bills.map { it.periodStart })
    }
}
