package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Upsert
    suspend fun upsert(payment: PaymentEntity): Long

    @Delete
    suspend fun delete(payment: PaymentEntity)

    @Query("SELECT * FROM payments ORDER BY date DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY date DESC")
    fun observeByBill(billId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE billId = :billId")
    suspend fun totalPaidForBill(billId: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE date BETWEEN :start AND :end")
    suspend fun totalIncomeBetween(start: String, end: String): Double

    @Query(
        "SELECT COALESCE(SUM(p.amount), 0.0) FROM payments p " +
            "JOIN leases l ON p.leaseId = l.id " +
            "JOIN units u ON l.unitId = u.id " +
            "WHERE u.propertyId = :propertyId AND p.date BETWEEN :start AND :end",
    )
    suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getById(id: Long): PaymentEntity?

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}
