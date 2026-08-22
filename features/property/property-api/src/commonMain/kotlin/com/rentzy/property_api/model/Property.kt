package com.rentzy.property_api.model

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.UnitStatus

/** A building or location owned by the landlord. */
data class Property(
    val id: Long = 0,
    val name: String,
    val address: String = "",
    val notes: String? = null,
)

/** A rentable space within a [Property]. */
data class RentalUnit(
    val id: Long = 0,
    val propertyId: Long,
    val label: String,
    val rentalTypeId: Long? = null,
    val baseRentAmount: Double = 0.0,
    val billingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
    val status: UnitStatus = UnitStatus.VACANT,
    val notes: String? = null,
)

/** A landlord-defined category of rental (e.g. Boarding Room, House, Shop). */
data class RentalType(
    val id: Long = 0,
    val name: String,
    val defaultBillingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
)
