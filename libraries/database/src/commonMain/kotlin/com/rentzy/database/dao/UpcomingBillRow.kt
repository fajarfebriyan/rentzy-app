package com.rentzy.database.dao

data class UpcomingBillRow(
    val billId: Long,
    val amount: Double,
    val dueDate: String,
    val status: String,
    val tenantName: String,
    val unitLabel: String,
)
