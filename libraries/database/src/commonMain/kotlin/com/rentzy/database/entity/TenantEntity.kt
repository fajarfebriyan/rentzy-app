package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A person who rents a unit. */
@Entity(tableName = "tenants")
data class TenantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val emergencyContact: String? = null,
    val idNumber: String? = null,
    val notes: String? = null,
)
