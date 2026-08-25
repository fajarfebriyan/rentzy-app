package com.rentzy.property_api.model

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/** A property row on the Properti list, with occupancy derived from its units. */
data class PropertyListItem(
    val property: Property,
    val unitCount: Int,
    val occupiedCount: Int,
) {
    val vacantCount: Int get() = unitCount - occupiedCount
    val occupancyRatio: Float get() = if (unitCount == 0) 0f else occupiedCount.toFloat() / unitCount
}

/** A unit row on the property-detail list, with the current tenant's name (if occupied). */
data class UnitListItem(
    val unit: RentalUnit,
    val tenantName: String?,
)

/** The active tenant's contact info for the unit-detail screen. */
data class TenantContact(
    val name: String,
    val phone: String,
)

/** The active lease's headline terms for the unit-detail screen. */
data class LeaseSummary(
    val billingPeriod: BillingPeriod,
    val dueDayOfPeriod: Int,
    val startDate: LocalDate,
    val depositAmount: Double,
)

/** One row in the unit-detail "bill history" list. */
data class BillHistoryItem(
    val id: Long,
    val periodStart: LocalDate,
    val dueDate: LocalDate,
    val paidDate: LocalDate?,
    val amount: Double,
    val status: BillStatus,
)

/** Everything the unit-detail screen (07) shows. [tenant]/[lease] are null when vacant. */
data class UnitDetail(
    val unit: RentalUnit,
    val propertyName: String,
    val rentalTypeName: String?,
    val tenant: TenantContact?,
    val lease: LeaseSummary?,
    val bills: List<BillHistoryItem>,
    val activeLeaseId: Long? = null,
    val tenantId: Long? = null,
)
