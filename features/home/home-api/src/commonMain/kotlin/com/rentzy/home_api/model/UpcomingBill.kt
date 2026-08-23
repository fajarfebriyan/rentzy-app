package com.rentzy.home_api.model

import kotlinx.datetime.LocalDate

enum class BillUrgency { LATE, DUE_SOON, UPCOMING }

data class UpcomingBill(
    val billId: Long,
    val tenantName: String,
    val unitLabel: String,
    val amount: Double,
    val dueDate: LocalDate,
    val urgency: BillUrgency,
)
