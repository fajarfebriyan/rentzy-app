package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.PropertyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PropertyDao {

    @Upsert
    suspend fun upsert(property: PropertyEntity): Long

    @Delete
    suspend fun delete(property: PropertyEntity)

    @Query("SELECT * FROM properties ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PropertyEntity>>

    @Query("SELECT * FROM properties WHERE id = :id")
    suspend fun getById(id: Long): PropertyEntity?

    @Query("SELECT COUNT(*) FROM properties")
    suspend fun count(): Int

    @Query("DELETE FROM properties")
    suspend fun deleteAll()
}
