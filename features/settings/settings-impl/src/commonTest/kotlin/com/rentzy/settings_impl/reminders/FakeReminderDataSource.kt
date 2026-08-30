package com.rentzy.settings_impl.reminders

class FakeReminderDataSource(
    private val bills: List<ReminderPlanner.BillInput> = emptyList(),
    private val leases: List<ReminderPlanner.LeaseInput> = emptyList(),
) : ReminderDataSource {
    override suspend fun upcomingBills(untilIsoDate: String, limit: Int) = bills
    override suspend fun expiringLeases(untilIsoDate: String, limit: Int) = leases
}
