package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/** A tenant, as edited in the add/edit sheet. */
data class Tenant(
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val emergencyContact: String? = null,
    val idNumber: String? = null,
    val notes: String? = null,
)

/** One row on the tenants list (08). [unitLabel] null ⇒ no active lease. */
data class TenantListItem(
    val tenantId: Long,
    val name: String,
    val initials: String,
    val unitLabel: String?,
    val paymentStatus: BillStatus?,
)

/** One active lease shown on the tenant detail (09). A tenant may hold several at once. */
data class ActiveLease(
    val leaseId: Long,
    val unitLabel: String,
    val rentAmount: Double,
    val billingPeriod: BillingPeriod,
    val startDate: LocalDate,
)

/** Everything the tenant-detail screen (09) shows. [activeLeases] is empty when none are active. */
data class TenantDetail(
    val tenant: Tenant,
    val unitSubtitle: String?,
    val activeLeases: List<ActiveLease>,
)

/** A vacant unit option for the lease form (10). */
data class UnitOption(
    val unitId: Long,
    val label: String,
    val baseRentAmount: Double,
    val billingPeriod: BillingPeriod,
)

/** A tenant option for the lease-form picker. */
data class TenantOption(val tenantId: Long, val name: String)

/** Input for creating a lease (10). */
data class NewLeaseInput(
    val unitId: Long,
    val tenantId: Long,
    val rentAmount: Double,
    val billingPeriod: BillingPeriod,
    val dueDayOfPeriod: Int,
    val depositAmount: Double,
    val startDate: LocalDate,
    val endDate: LocalDate?,
)
