package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import kotlinx.datetime.LocalDate

/** A contract binding a tenant to a unit for a period of time. */
@Entity(
    tableName = "leases",
    foreignKeys = [
        ForeignKey(
            entity = UnitEntity::class,
            parentColumns = ["id"],
            childColumns = ["unitId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TenantEntity::class,
            parentColumns = ["id"],
            childColumns = ["tenantId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("unitId"), Index("tenantId")],
)
data class LeaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val unitId: Long,
    val tenantId: Long,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val rentAmount: Double,
    val billingPeriod: BillingPeriod = BillingPeriod.MONTHLY,
    val dueDayOfPeriod: Int = 1,
    val depositAmount: Double = 0.0,
    val status: LeaseStatus = LeaseStatus.ACTIVE,
)
