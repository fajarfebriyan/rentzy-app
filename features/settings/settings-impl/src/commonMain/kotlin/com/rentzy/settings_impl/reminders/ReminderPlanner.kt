package com.rentzy.settings_impl.reminders

import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.platform.ScheduledReminder
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Pure decision logic: given bills, leases and reminder settings, computes the
 * exact set of notifications that should exist. Shared across platforms — Android
 * will reuse this verbatim once its Notifier is implemented.
 */
object ReminderPlanner {

    const val LEASE_OFFSET_DAYS = 30
    const val FIRE_HORIZON_DAYS = 90
    const val MAX_PENDING = 60
    private const val FIRE_HOUR = 9
    private const val FIRE_MINUTE = 0

    data class BillInput(
        val billId: Long,
        val amount: Double,
        val dueDate: LocalDate,
        val tenantName: String,
        val unitLabel: String,
    )

    data class LeaseInput(
        val leaseId: Long,
        val endDate: LocalDate,
        val tenantName: String,
        val unitLabel: String,
    )

    data class Config(
        val billEnabled: Boolean,
        val billOffsetDays: Int,
        val leaseEnabled: Boolean,
        val currencyCode: String,
        val strings: ReminderStrings,
    )

    fun plan(
        now: Instant,
        zone: TimeZone,
        config: Config,
        bills: List<BillInput>,
        leases: List<LeaseInput>,
    ): List<ScheduledReminder> {
        val today = now.toLocalDateTime(zone).date
        val horizonDate = today.plus(FIRE_HORIZON_DAYS, DateTimeUnit.DAY)
        val out = mutableListOf<ScheduledReminder>()

        if (config.billEnabled) {
            for (b in bills) {
                val fireDate = b.dueDate.minus(config.billOffsetDays, DateTimeUnit.DAY)
                if (fireDate > horizonDate) continue
                val fireAt = fireDate.atTime(FIRE_HOUR, FIRE_MINUTE).toInstant(zone)
                if (fireAt <= now) continue
                out += ScheduledReminder(
                    id = "bill-${b.billId}",
                    title = config.strings.billTitle,
                    body = config.strings.billBody(
                        b.tenantName, b.unitLabel, b.dueDate, formatCurrency(b.amount, config.currencyCode),
                    ),
                    atEpochSeconds = fireAt.epochSeconds,
                )
            }
        }

        if (config.leaseEnabled) {
            for (l in leases) {
                val fireDate = l.endDate.minus(LEASE_OFFSET_DAYS, DateTimeUnit.DAY)
                if (fireDate > horizonDate) continue
                val fireAt = fireDate.atTime(FIRE_HOUR, FIRE_MINUTE).toInstant(zone)
                if (fireAt <= now) continue
                out += ScheduledReminder(
                    id = "lease-${l.leaseId}",
                    title = config.strings.leaseTitle,
                    body = config.strings.leaseBody(l.tenantName, l.unitLabel, l.endDate),
                    atEpochSeconds = fireAt.epochSeconds,
                )
            }
        }

        return out.sortedBy { it.atEpochSeconds }.take(MAX_PENDING)
    }
}
