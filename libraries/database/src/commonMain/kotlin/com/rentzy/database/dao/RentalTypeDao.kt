package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.RentalTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalTypeDao {

    @Upsert
    suspend fun upsert(rentalType: RentalTypeEntity): Long

    @Delete
    suspend fun delete(rentalType: RentalTypeEntity)

    @Query("SELECT * FROM rental_types ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<RentalTypeEntity>>

    @Query("SELECT * FROM rental_types WHERE id = :id")
    suspend fun getById(id: Long): RentalTypeEntity?

    @Query("DELETE FROM rental_types")
    suspend fun deleteAll()
}
