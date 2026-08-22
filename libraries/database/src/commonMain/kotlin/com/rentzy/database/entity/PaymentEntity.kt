package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDate

/**
 * A payment that settles a bill (fully or partially). Always references a lease;
 * optionally references a specific bill.
 */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = LeaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["leaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("leaseId"), Index("billId")],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leaseId: Long,
    val billId: Long? = null,
    val date: LocalDate,
    val amount: Double,
    val method: String? = null,
    val note: String? = null,
)
