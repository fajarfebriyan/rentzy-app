package com.rentzy.database.dao

/** An active, expiring lease joined with tenant + unit labels, for reminders. */
data class ExpiringLeaseRow(
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
    val endDate: String,
)
