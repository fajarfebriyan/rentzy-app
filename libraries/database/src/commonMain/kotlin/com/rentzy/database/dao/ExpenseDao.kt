package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Upsert
    suspend fun upsert(expense: ExpenseEntity): Long

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE propertyId = :propertyId ORDER BY date DESC")
    fun observeByProperty(propertyId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE date BETWEEN :start AND :end")
    suspend fun totalExpenseBetween(start: String, end: String): Double

    @Query("SELECT * FROM expenses WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    fun observeBetween(start: String, end: String): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT category AS category, COALESCE(SUM(amount), 0.0) AS total " +
            "FROM expenses WHERE date BETWEEN :start AND :end GROUP BY category",
    )
    suspend fun categoryTotalsBetween(start: String, end: String): List<CategoryTotalRow>

    @Query(
        "SELECT COALESCE(SUM(amount), 0.0) FROM expenses " +
            "WHERE date BETWEEN :start AND :end AND propertyId = :propertyId",
    )
    suspend fun totalExpenseBetweenForProperty(start: String, end: String, propertyId: Long): Double

    @Query(
        "SELECT category AS category, COALESCE(SUM(amount), 0.0) AS total FROM expenses " +
            "WHERE date BETWEEN :start AND :end AND propertyId = :propertyId GROUP BY category",
    )
    suspend fun categoryTotalsBetweenForProperty(
        start: String,
        end: String,
        propertyId: Long,
    ): List<CategoryTotalRow>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntity?

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
