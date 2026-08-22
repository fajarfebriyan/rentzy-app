package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.UnitStatus

/** A rentable space (room / house / shop) belonging to a property. */
@Entity(
    tableName = "units",
    foreignKeys = [
        ForeignKey(
            entity = PropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["propertyId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RentalTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["rentalTypeId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("propertyId"), Index("rentalTypeId")],
)
data class UnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val propertyId: Long,
    val label: String,
    val rentalTypeId: Long? = null,
    val baseRentAmount: Double = 0.0,
    val billingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
    val status: UnitStatus = UnitStatus.VACANT,
    val notes: String? = null,
)
