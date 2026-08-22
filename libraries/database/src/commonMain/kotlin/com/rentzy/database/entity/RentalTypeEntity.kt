package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rentzy.baseclass.domain.BillingPeriod

/** A landlord-defined rental type (e.g. Boarding Room, House, Shop). */
@Entity(tableName = "rental_types")
data class RentalTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val defaultBillingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
)
