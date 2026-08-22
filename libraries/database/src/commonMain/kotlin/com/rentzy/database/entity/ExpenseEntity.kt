package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDate

/** A standalone financial outflow, optionally tied to a property. */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = PropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["propertyId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("propertyId")],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val propertyId: Long? = null,
    val category: String,
    val amount: Double,
    val date: LocalDate,
    val note: String? = null,
)
