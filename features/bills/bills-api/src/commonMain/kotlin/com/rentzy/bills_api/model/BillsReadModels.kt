package com.rentzy.bills_api.model

import com.rentzy.baseclass.domain.BillStatus
import kotlinx.datetime.LocalDate

/** Status filter chips on the bills list (Semua / Belum bayar / Sebagian / Telat). */
enum class BillFilter { ALL, UNPAID, PARTIAL, LATE }

/** How a payment was received. Stable keys; labels localized in BillsStrings. */
enum class PaymentMethod { CASH, TRANSFER, OTHER }

/** One row on the bills list (11). */
data class BillListItem(
    val id: Long,
    val leaseId: Long,
    val tenant: String,
    val unit: String,
    val propertyName: String,
    val phone: String,
    val amount: Double,
    val paid: Double,
    val status: BillStatus,
    val periodStart: LocalDate,
    val dueDate: LocalDate,
    val description: String?,
) {
    val remaining: Double get() = (amount - paid).coerceAtLeast(0.0)
    val actionable: Boolean get() = status != BillStatus.PAID
}

/** Drives the record-payment sheet (12). */
data class PaymentTarget(
    val billId: Long,
    val leaseId: Long,
    val tenant: String,
    val unit: String,
    val periodStart: LocalDate,
    val amount: Double,
    val alreadyPaid: Double,
) {
    val remaining: Double get() = (amount - alreadyPaid).coerceAtLeast(0.0)
}

/** An active lease pickable in the manual-bill form (13). */
data class LeaseOption(
    val leaseId: Long,
    val tenant: String,
    val unit: String,
)
