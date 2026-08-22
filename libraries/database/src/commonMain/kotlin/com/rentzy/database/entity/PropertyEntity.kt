package com.rentzy.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A building or location that contains one or more rentable units. */
@Entity(tableName = "properties")
data class PropertyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val notes: String? = null,
)
