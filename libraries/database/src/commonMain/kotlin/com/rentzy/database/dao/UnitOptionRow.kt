package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillingPeriod

/** A vacant unit as a pickable option for the lease form, with its property name and base terms. */
data class UnitOptionRow(
    val unitId: Long,
    val label: String,
    val propertyName: String,
    val baseRentAmount: Double,
    val billingPeriod: BillingPeriod,
)
