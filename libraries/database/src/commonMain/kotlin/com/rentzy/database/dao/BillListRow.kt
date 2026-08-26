package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillStatus
import kotlinx.datetime.LocalDate

/** One bills-list row joined to its lease's tenant + unit, with total paid. */
data class BillListRow(
    val billId: Long,
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
    val propertyName: String,
    val phone: String,
    val amount: Double,
    val paid: Double,
    val status: BillStatus,
    val periodStart: LocalDate,
    val dueDate: LocalDate,
    val description: String?,
)
