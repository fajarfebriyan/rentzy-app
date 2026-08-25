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

    @Query(
        """
        SELECT u.id AS unitId, u.label AS label, p.name AS propertyName,
               u.baseRentAmount AS baseRentAmount, u.billingPeriod AS billingPeriod
        FROM units u
        JOIN properties p ON u.propertyId = p.id
        WHERE u.status = 'VACANT'
        ORDER BY p.name COLLATE NOCASE ASC, u.label COLLATE NOCASE ASC
        """,
    )
    fun observeVacantOptions(): Flow<List<UnitOptionRow>>
}
