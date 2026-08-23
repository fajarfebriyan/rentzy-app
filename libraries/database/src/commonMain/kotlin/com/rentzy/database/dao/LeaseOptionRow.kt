package com.rentzy.database.dao

/** An active lease as a pickable option (tenant + unit) for the manual-bill form. */
data class LeaseOptionRow(
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
)
