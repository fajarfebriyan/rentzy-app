package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Pure derivation of the recurring rent bills a lease should have by [today].
 * MONTHLY steps by month, YEARLY by year; CUSTOM has no derivable interval and
 * yields nothing (manual bills only). Generation is bounded by the lease end date.
 */
class BillScheduleGenerator {

    fun billsToGenerate(
        lease: LeaseEntity,
        today: LocalDate,
        existingPeriodStarts: Set<LocalDate>,
    ): List<BillEntity> {
        val step: DateTimeUnit.DateBased = when (lease.billingPeriod) {
            BillingPeriod.MONTHLY -> DateTimeUnit.MONTH
            BillingPeriod.YEARLY -> DateTimeUnit.YEAR
            BillingPeriod.CUSTOM -> return emptyList()
        }
        // Idempotency is per billing period (calendar month for MONTHLY, calendar year for
        // YEARLY), not per exact start date — a bill seeded/created for the same period on a
        // different day-of-month must still count as "already billed" and never be duplicated.
        val existingKeys = existingPeriodStarts.mapTo(HashSet()) { periodKey(it, lease.billingPeriod) }
        val result = mutableListOf<BillEntity>()
        val endDate = lease.endDate
        var periodStart = lease.startDate
        while (periodStart <= today && (endDate == null || periodStart <= endDate)) {
            val nextStart = periodStart.plus(1, step)
            if (periodKey(periodStart, lease.billingPeriod) !in existingKeys) {
                result += BillEntity(
                    leaseId = lease.id,
                    periodStart = periodStart,
                    periodEnd = nextStart.minus(1, DateTimeUnit.DAY),
                    dueDate = dueDateFor(periodStart, lease.dueDayOfPeriod),
                    amount = lease.rentAmount,
                    status = BillStatus.UNPAID,
                    source = BillSource.AUTO,
                    description = null,
                )
            }
            periodStart = nextStart
        }
        return result
    }

    /** A comparable key for the billing period a [date] falls in. */
    private fun periodKey(date: LocalDate, period: BillingPeriod): Int = when (period) {
        BillingPeriod.YEARLY -> date.year
        else -> date.year * 12 + (date.monthNumber - 1) // MONTHLY (CUSTOM returns earlier)
    }

    private fun dueDateFor(periodStart: LocalDate, dueDay: Int): LocalDate {
        val lastDay = lastDayOfMonth(periodStart)
        val day = dueDay.coerceIn(1, lastDay)
        return LocalDate(periodStart.year, periodStart.monthNumber, day)
    }

    private fun lastDayOfMonth(d: LocalDate): Int {
        val firstOfMonth = LocalDate(d.year, d.monthNumber, 1)
        return firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).dayOfMonth
    }
}
