package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.BillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {

    @Upsert
    suspend fun upsert(bill: BillEntity): Long

    @Delete
    suspend fun delete(bill: BillEntity)

    @Query("SELECT * FROM bills ORDER BY dueDate ASC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE status = :status ORDER BY dueDate ASC")
    fun observeByStatus(status: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId ORDER BY periodStart DESC")
    fun observeByLease(leaseId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE dueDate <= :until AND status IN ('UNPAID', 'PARTIAL', 'LATE') ORDER BY dueDate ASC")
    fun observeDueBefore(until: String): Flow<List<BillEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM bills WHERE status IN ('UNPAID', 'PARTIAL', 'LATE')")
    suspend fun totalOutstanding(): Double

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: Long): BillEntity?
}
