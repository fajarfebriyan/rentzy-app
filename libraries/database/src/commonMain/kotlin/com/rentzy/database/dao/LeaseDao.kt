package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.LeaseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaseDao {

    @Upsert
    suspend fun upsert(lease: LeaseEntity): Long

    @Delete
    suspend fun delete(lease: LeaseEntity)

    @Query("SELECT * FROM leases ORDER BY startDate DESC")
    fun observeAll(): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases WHERE unitId = :unitId ORDER BY startDate DESC")
    fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases WHERE tenantId = :tenantId ORDER BY startDate DESC")
    fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>>

    @Query("SELECT * FROM leases WHERE status = 'ACTIVE' AND endDate IS NOT NULL AND endDate <= :until ORDER BY endDate ASC")
    fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>>

    @Query(
        """
        SELECT l.id AS leaseId, t.name AS tenantName, u.label AS unitLabel, l.endDate AS endDate
        FROM leases l
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE l.status = 'ACTIVE' AND l.endDate IS NOT NULL AND l.endDate <= :until
        ORDER BY l.endDate ASC
        LIMIT :limit
        """,
    )
    suspend fun expiringWithTenantUnit(until: String, limit: Int): List<ExpiringLeaseRow>

    @Query("SELECT * FROM leases WHERE id = :id")
    suspend fun getById(id: Long): LeaseEntity?

    @Query("DELETE FROM leases")
    suspend fun deleteAll()

    @Query("SELECT * FROM leases WHERE status = 'ACTIVE'")
    suspend fun activeLeases(): List<LeaseEntity>

    @Query(
        """
        SELECT l.id AS leaseId, t.name AS tenantName, u.label AS unitLabel
        FROM leases l
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE l.status = 'ACTIVE'
        ORDER BY t.name ASC
        """,
    )
    fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>>
}
