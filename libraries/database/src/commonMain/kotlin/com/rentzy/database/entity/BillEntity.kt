package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import kotlinx.datetime.LocalDate

/** An invoice for a single billing period of a lease. */
@Entity(
    tableName = "bills",
    foreignKeys = [
        ForeignKey(
            entity = LeaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["leaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("leaseId")],
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leaseId: Long,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val dueDate: LocalDate,
    val amount: Double,
    val status: BillStatus = BillStatus.UNPAID,
    val source: BillSource = BillSource.AUTO,
    val description: String? = null,
    /**
     * Soft-delete flag. A voided bill is hidden from every list/total but its row is
     * KEPT so the auto-generator still treats that billing period as "already billed"
     * and never re-creates it. Manual bills are hard-deleted instead (see BillRepository).
     */
    val voided: Boolean = false,
)
