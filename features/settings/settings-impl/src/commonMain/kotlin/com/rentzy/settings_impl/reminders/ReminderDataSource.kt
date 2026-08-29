package com.rentzy.settings_impl.reminders

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import kotlinx.datetime.LocalDate

/** Narrow DB reader for the reminder sync, so it can be faked in tests. */
interface ReminderDataSource {
    suspend fun upcomingBills(untilIsoDate: String, limit: Int): List<ReminderPlanner.BillInput>
    suspend fun expiringLeases(untilIsoDate: String, limit: Int): List<ReminderPlanner.LeaseInput>
}

/** Room-backed [ReminderDataSource]. */
class DaoReminderDataSource(
    private val billDao: BillDao,
    private val leaseDao: LeaseDao,
) : ReminderDataSource {

    override suspend fun upcomingBills(untilIsoDate: String, limit: Int): List<ReminderPlanner.BillInput> =
        billDao.upcomingWithTenantUnit(untilIsoDate, limit).map { row ->
            ReminderPlanner.BillInput(
                billId = row.billId,
                amount = row.amount,
                dueDate = LocalDate.parse(row.dueDate),
                tenantName = row.tenantName,
                unitLabel = row.unitLabel,
            )
        }

    override suspend fun expiringLeases(untilIsoDate: String, limit: Int): List<ReminderPlanner.LeaseInput> =
        leaseDao.expiringWithTenantUnit(untilIsoDate, limit).map { row ->
            ReminderPlanner.LeaseInput(
                leaseId = row.leaseId,
                endDate = LocalDate.parse(row.endDate),
                tenantName = row.tenantName,
                unitLabel = row.unitLabel,
            )
        }
}
