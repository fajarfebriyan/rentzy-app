package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillStatus

/** A tenant row for the list (08): current unit/property + latest bill status of the active lease. */
data class TenantListRow(
    val tenantId: Long,
    val name: String,
    val phone: String,
    val unitLabel: String?,
    val propertyName: String?,
    val latestBillStatus: BillStatus?,
)
