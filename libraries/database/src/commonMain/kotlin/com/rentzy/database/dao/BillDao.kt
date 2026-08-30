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

    /** Hard-deletes a bill by id (used for manual bills, which are never regenerated). */
    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Soft-deletes an auto bill: hidden everywhere, but the row stays so the period
     *  is not regenerated. */
    @Query("UPDATE bills SET voided = 1 WHERE id = :id")
    suspend fun voidById(id: Long)

    @Query("SELECT * FROM bills WHERE voided = 0 ORDER BY dueDate ASC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE status = :status AND voided = 0 ORDER BY dueDate ASC")
    fun observeByStatus(status: String): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId AND voided = 0 ORDER BY periodStart DESC")
    fun observeByLease(leaseId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE dueDate <= :until AND status IN ('UNPAID', 'PARTIAL', 'LATE') AND voided = 0 ORDER BY dueDate ASC")
    fun observeDueBefore(until: String): Flow<List<BillEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM bills WHERE status IN ('UNPAID', 'PARTIAL', 'LATE') AND voided = 0")
    suspend fun totalOutstanding(): Double

    @Query("SELECT COUNT(*) FROM bills WHERE voided = 0 AND (status = 'LATE' OR (status IN ('UNPAID','PARTIAL') AND dueDate < :today))")
    suspend fun countOverdue(today: String): Int

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM bills WHERE voided = 0 AND (status = 'LATE' OR (status IN ('UNPAID','PARTIAL') AND dueDate < :today))")
    suspend fun overdueAmount(today: String): Double

    @Query(
        """
        SELECT b.id AS billId, b.amount AS amount, b.dueDate AS dueDate, b.status AS status,
               t.name AS tenantName, u.label AS unitLabel
        FROM bills b
        JOIN leases l ON b.leaseId = l.id
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE b.status IN ('UNPAID','PARTIAL','LATE') AND b.dueDate <= :until AND b.voided = 0
        ORDER BY b.dueDate ASC
        LIMIT :limit
        """,
    )
    suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: Long): BillEntity?

    @Query("DELETE FROM bills")
    suspend fun deleteAll()

    /**
     * Bills list: unpaid/partial/late always shown; PAID bills only within the recent
     * window (dueDate >= :paidSince). Sorted with outstanding first, then newest first
     * within each group. Pass a very old [paidSince] to fetch every bill unwindowed.
     */
    @Query(
        """
        SELECT b.id AS billId, b.leaseId AS leaseId, t.name AS tenantName, u.label AS unitLabel,
               prop.name AS propertyName, t.phone AS phone, b.amount AS amount,
               COALESCE(SUM(pay.amount), 0.0) AS paid,
               b.status AS status, b.periodStart AS periodStart, b.dueDate AS dueDate,
               b.description AS description
        FROM bills b
        JOIN leases l ON b.leaseId = l.id
        JOIN units u ON l.unitId = u.id
        JOIN properties prop ON u.propertyId = prop.id
        JOIN tenants t ON l.tenantId = t.id
        LEFT JOIN payments pay ON pay.billId = b.id
        WHERE b.voided = 0 AND (b.status != 'PAID' OR b.dueDate >= :paidSince)
        GROUP BY b.id
        ORDER BY (b.status = 'PAID') ASC, b.periodStart DESC, b.dueDate DESC
        """,
    )
    fun observeBillListRows(paidSince: String): Flow<List<BillListRow>>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId")
    suspend fun forLease(leaseId: Long): List<BillEntity>

    @Query("SELECT * FROM bills WHERE status IN ('UNPAID','PARTIAL') AND dueDate < :today AND voided = 0")
    suspend fun overdueUnpaid(today: String): List<BillEntity>
}
