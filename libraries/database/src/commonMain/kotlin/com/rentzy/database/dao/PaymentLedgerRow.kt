package com.rentzy.database.dao

import kotlinx.datetime.LocalDate

/** One income row for the finance report ledger: a payment joined to its unit + tenant. */
data class PaymentLedgerRow(
    val date: LocalDate,
    val amount: Double,
    val unitLabel: String,
    val tenantName: String,
    val note: String?,
)
