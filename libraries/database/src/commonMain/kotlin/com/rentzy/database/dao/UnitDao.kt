package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UnitDao {

    @Upsert
    suspend fun upsert(unit: UnitEntity): Long

    @Delete
    suspend fun delete(unit: UnitEntity)

    @Query("SELECT * FROM units ORDER BY label COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE propertyId = :propertyId ORDER BY label COLLATE NOCASE ASC")
    fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE id = :id")
    suspend fun getById(id: Long): UnitEntity?

    @Query("SELECT COUNT(*) FROM units")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM units WHERE status = 'OCCUPIED'")
    suspend fun countOccupied(): Int

    @Query("DELETE FROM units")
    suspend fun deleteAll()
}
